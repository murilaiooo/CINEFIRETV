from pathlib import Path

root = Path(__file__).resolve().parents[1]
player = root / 'app/src/main/java/com/cinefiretv/player/PlayerManager.kt'
code = player.read_text(encoding='utf-8')
old = '''            } else if (isExtraBufferingEnabled(context)) {
                setLoadControl('''
new = '''            } else if (android.os.Build.VERSION.SDK_INT == 28 && android.os.Build.MODEL == "AFTHA001") {
                // Hisense Fire TV: avoid the 300s extra-buffer profile (which could consume
                // over 1 GB at high-bitrate 4K). Keep a real byte cap on this 1.6 GB device,
                // and require a healthier buffer after network/decoder stalls.
                val extra = isExtraBufferingEnabled(context)
                setLoadControl(
                    DefaultLoadControl.Builder()
                        .setBufferDurationsMs(
                            if (extra) 30_000 else 20_000,
                            if (extra) 150_000 else 75_000,
                            2_500,
                            if (extra) 10_000 else 8_000,
                        )
                        .setTargetBufferBytes((if (extra) 160 else 128) * 1024 * 1024)
                        .build()
                )
            } else if (isExtraBufferingEnabled(context)) {
                setLoadControl('''
assert code.count(old) == 1, 'PlayerManager anchor not unique'
player.write_text(code.replace(old, new), encoding='utf-8')

renderer = root / 'app/src/main/java/com/cinefiretv/player/playback/AvOffsetRenderersFactory.kt'
code = renderer.read_text(encoding='utf-8')
old = ''') : DefaultRenderersFactory(context) {
    override fun buildVideoRenderers('''
new = ''') : DefaultRenderersFactory(context) {
    init {
        // Google Media3 recommends asynchronous MediaCodec queueing for frame stutter on
        // Android 6-11. Scope this experiment to the observed Fire OS 7 TV only.
        // getCodecAdapterFactory() used by OffsetVideoRenderer picks up this configuration.
        if (android.os.Build.VERSION.SDK_INT == 28 && android.os.Build.MODEL == "AFTHA001") {
            forceEnableMediaCodecAsynchronousQueueing()
        }
    }

    override fun buildVideoRenderers('''
assert code.count(old) == 1, 'Renderer factory anchor not unique'
renderer.write_text(code.replace(old, new), encoding='utf-8')

diag = root / 'app/src/main/java/com/cinefiretv/player/playback/PlayerDiagnostics.kt'
code = diag.read_text(encoding='utf-8')
old = '''        override fun onPlaybackStateChanged(
            eventTime: AnalyticsListener.EventTime,
            state: Int
        ) {
            when (state) {'''
new = '''        override fun onPlaybackStateChanged(
            eventTime: AnalyticsListener.EventTime,
            state: Int
        ) {
            if (android.os.Build.MODEL == "AFTHA001") {
                android.util.Log.i("CINEFIRETV4KDiagnostics",
                    "state=${stateToString(state)} bufferAheadMs=${(player.bufferedPosition - player.currentPosition).coerceAtLeast(0L)}")
            }
            when (state) {'''
assert code.count(old) == 1, 'PlayerDiagnostics anchor not unique'
code = code.replace(old, new)
old = '''    private val analyticsListener = object : AnalyticsListener {
        override fun onVideoDecoderInitialized('''
new = '''    private val analyticsListener = object : AnalyticsListener {
        override fun onDroppedVideoFrames(
            eventTime: AnalyticsListener.EventTime,
            droppedFrames: Int,
            elapsedMs: Long
        ) {
            if (android.os.Build.MODEL == "AFTHA001") {
                android.util.Log.w("CINEFIRETV4KDiagnostics",
                    "droppedVideoFrames=$droppedFrames intervalMs=$elapsedMs")
            }
        }

        override fun onVideoDecoderInitialized('''
assert code.count(old) == 1, 'Diagnostics listener anchor not unique'
diag.write_text(code.replace(old, new), encoding='utf-8')

gradle = root / 'app/build.gradle.kts'
code = gradle.read_text(encoding='utf-8')
assert code.count('versionCode = 5809') == 1
assert code.count('versionName = "5.8-personal.9"') == 1
code = code.replace('versionCode = 5809', 'versionCode = 5810')
code = code.replace('versionName = "5.8-personal.9"', 'versionName = "5.8-personal.10"')
gradle.write_text(code, encoding='utf-8')
print('PATCH_DONE: targeted TV buffer, async queue, playback diagnostics, 5.8-personal.10')
