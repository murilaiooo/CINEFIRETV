# Issue #20: local dependency notice inventory

Date: 2026-11-04. Source: current app/build.gradle.kts and existing local Maven POM cache.
No dependency download or external validation was performed. This inventory covers literal direct runtime coordinates only, not every transitive dependency, inlined source or native component.

**Overall status: PARTIAL; release licensing remains BLOCKED.** POM declarations are evidence of declared metadata, not a grant of rights or proof that required notices reach APK users. Parent-inherited licenses and redistribution obligations require authoritative review.

The root LICENSE remains effectively empty. The build still excludes META-INF/LICENSE* and META-INF/NOTICE*; this inventory does not silently change packaging or select a replacement project license.

| Direct dependency | Status | Declared POM license | Declared URL |
| --- | --- | --- | --- |
| androidx.activity:activity-ktx:1.9.3 | PARTIAL | The Apache Software License, Version 2.0 | http://www.apache.org/licenses/LICENSE-2.0.txt |
| androidx.appcompat:appcompat:1.7.0 | PARTIAL | The Apache Software License, Version 2.0 | http://www.apache.org/licenses/LICENSE-2.0.txt |
| androidx.car.app:app:1.7.0 | PARTIAL | The Apache Software License, Version 2.0 | http://www.apache.org/licenses/LICENSE-2.0.txt |
| androidx.core:core-ktx:1.13.1 | PARTIAL | The Apache Software License, Version 2.0 | http://www.apache.org/licenses/LICENSE-2.0.txt |
| androidx.media3:media3-exoplayer-dash:1.4.1 | PARTIAL | The Apache Software License, Version 2.0 | http://www.apache.org/licenses/LICENSE-2.0.txt |
| androidx.media3:media3-exoplayer-hls:1.4.1 | PARTIAL | The Apache Software License, Version 2.0 | http://www.apache.org/licenses/LICENSE-2.0.txt |
| androidx.media3:media3-exoplayer-rtsp:1.4.1 | PARTIAL | The Apache Software License, Version 2.0 | http://www.apache.org/licenses/LICENSE-2.0.txt |
| androidx.media3:media3-exoplayer:1.4.1 | PARTIAL | The Apache Software License, Version 2.0 | http://www.apache.org/licenses/LICENSE-2.0.txt |
| androidx.media3:media3-session:1.4.1 | PARTIAL | The Apache Software License, Version 2.0 | http://www.apache.org/licenses/LICENSE-2.0.txt |
| androidx.media3:media3-ui:1.4.1 | PARTIAL | The Apache Software License, Version 2.0 | http://www.apache.org/licenses/LICENSE-2.0.txt |
| androidx.mediarouter:mediarouter:1.7.0 | PARTIAL | The Apache Software License, Version 2.0 | http://www.apache.org/licenses/LICENSE-2.0.txt |
| androidx.recyclerview:recyclerview:1.3.2 | PARTIAL | The Apache Software License, Version 2.0 | http://www.apache.org/licenses/LICENSE-2.0.txt |
| androidx.room:room-ktx:2.6.1 | PARTIAL | The Apache Software License, Version 2.0 | http://www.apache.org/licenses/LICENSE-2.0.txt |
| androidx.room:room-runtime:2.6.1 | PARTIAL | The Apache Software License, Version 2.0 | http://www.apache.org/licenses/LICENSE-2.0.txt |
| androidx.tvprovider:tvprovider:1.1.0 | PARTIAL | The Apache Software License, Version 2.0 | http://www.apache.org/licenses/LICENSE-2.0.txt |
| androidx.work:work-runtime-ktx:2.9.1 | PARTIAL | The Apache Software License, Version 2.0 | http://www.apache.org/licenses/LICENSE-2.0.txt |
| com.google.android.gms:play-services-cast-framework:21.5.0 | PARTIAL | Android Software Development Kit License | https://developer.android.com/studio/terms.html |
| com.google.code.gson:gson:2.10.1 | PARTIAL | Apache-2.0 | https://www.apache.org/licenses/LICENSE-2.0.txt |
| com.google.zxing:core:3.5.3 | PARTIAL | Not declared in this POM; parent/inheritance NOT VERIFIED |  |
| com.hierynomus:smbj:0.13.0 | PARTIAL | The Apache License, Version 2.0 | https://www.apache.org/licenses/LICENSE-2.0 |
| com.squareup.okhttp3:logging-interceptor:4.12.0 | PARTIAL | The Apache Software License, Version 2.0 | http://www.apache.org/licenses/LICENSE-2.0.txt |
| com.squareup.okhttp3:okhttp-dnsoverhttps:4.12.0 | PARTIAL | The Apache Software License, Version 2.0 | http://www.apache.org/licenses/LICENSE-2.0.txt |
| com.squareup.okhttp3:okhttp:4.12.0 | NOT RUN | Local POM not found |  |
| com.squareup.retrofit2:converter-gson:2.11.0 | PARTIAL | The Apache Software License, Version 2.0 | https://www.apache.org/licenses/LICENSE-2.0.txt |
| com.squareup.retrofit2:converter-scalars:2.11.0 | PARTIAL | The Apache Software License, Version 2.0 | https://www.apache.org/licenses/LICENSE-2.0.txt |
| com.squareup.retrofit2:retrofit:2.11.0 | PARTIAL | The Apache Software License, Version 2.0 | https://www.apache.org/licenses/LICENSE-2.0.txt |
| org.java-websocket:Java-WebSocket:1.5.3 | PARTIAL | MIT License | https://github.com/TooTallNate/Java-WebSocket/blob/master/LICENSE |
| org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1 | PARTIAL | The Apache Software License, Version 2.0 | https://www.apache.org/licenses/LICENSE-2.0.txt |
| org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.3 | PARTIAL | The Apache Software License, Version 2.0 | https://www.apache.org/licenses/LICENSE-2.0.txt |
| org.jsoup:jsoup:1.21.2 | PARTIAL | The MIT License | https://jsoup.org/license |
| org.mozilla:rhino:1.8.0 | PARTIAL | Mozilla Public License, Version 2.0 | http://www.mozilla.org/MPL/2.0/index.txt |
| org.nanohttpd:nanohttpd:2.3.1 | PARTIAL | Not declared in this POM; parent/inheritance NOT VERIFIED |  |
| org.slf4j:slf4j-nop:2.0.9 | PARTIAL | Not declared in this POM; parent/inheritance NOT VERIFIED |  |
| wang.harlon.quickjs:wrapper-android:3.2.3 | PARTIAL | The Apache License, Version 2.0 | http://www.apache.org/licenses/LICENSE-2.0.txt |

Required next action: reconcile upstream/derivative rights, inventory transitive/native and copied-source notices, then verify notice delivery from an actual release candidate. Do not publish, assume a license, or remove original attribution based on this table.

Installed debug APK inspection found two dependency notice files by path:
`META-INF/jsoup/LICENSE` and `okhttp3/internal/publicsuffix/NOTICE`. A third
notice-named entry is the unrelated `res/layout/item_sports_notice.xml` UI layout.
This partial inventory does not prove complete or user-accessible attribution.
No packaging exclusions or project license were changed.