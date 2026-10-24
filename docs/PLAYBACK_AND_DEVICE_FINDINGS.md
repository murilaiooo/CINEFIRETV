# Hisense Fire TV: 4K playback and performance evidence

Compiled 2026-10-24. These are results of specific earlier tests, not guaranteed present performance, privacy assurances or universal bitrate limits. Do not commit TV IP, private stream URLs, router credentials or public-network account data.

## Target hardware and symptoms

- Hisense 58U6HF Fire TV: Fire OS 7, Android 9/API 28, hardware identifier AFTHA001. Approximately 2 GB total RAM, with ~330-420MB available during historical testing.
- Wi-Fi 5GHz connection was strong in earlier tests (RSSI ~-34 to -41dBm), so Wi-Fi signal strength alone did not explain intermittent 4K stalls.
- Original problematic film (4K Dolby Vision) played smoothly on a PC, intermittently stalled on the TV. Media decoder logs included OMX.MS.DOLBY_VISION.Decoder; reported stream rate ~38-44Mb/s. Byte rate may burst higher than nominal codec rate.
- CINEFIRETV personal.10 and Just Player 0.217 both exhibited buffering in samples of the original problematic source. CINEFIRETV sampled buffer position ~0.6-0.9 seconds before pauses; Just Player counted three buffering events in ninety seconds despite ~52-69Mb/s reported traffic. VLC 3.7.1 also logged late frames/decoder warnings. No single cause established.

## Controlled reference samples (not user content)

In prior controlled LAN testing, a wired PC served public Jellyfin reference sample files to Fire TV through local Wi-Fi, bypassing WAN/VPN transit:
- HEVC Main10 4K/60fps ~39.38Mb/s, ~120-second extended reference: ended with no sampled buffering.
- HEVC Main10 4K/60fps ~59.06Mb/s, ~90-second extended reference: ended with no sampled buffering.
- Original Dolby Vision Profile 5 4K/60fps ~44.08Mb/s, ~30 seconds: Dolby Vision hardware decoder confirmed and playback ended without sampled buffering.
- A remux of Dolby Vision lost DV metadata; it was NOT proof of extended DV playback.
- Short ~30-second original sample downloads direct over HTTPS/WAN+WARP also ended without sampled buffering at ~44 and ~59Mb/s. This does NOT prove stability for a two-hour film.

## Buffer fix already imported from personal.10 source (AFTHA001/API28 scope)

| Mode | Min buffer | Max temporal buffer | Start after | Resume after rebuffer | Target bytes |
| --- | --- | --- | --- | --- | --- |
| Normal | 20s | 75s | 2.5s | 8s | 128MiB |
| Optional extra | 30s | 150s | existing player rule | 10s | 160MiB |

The existing code additionally enables an asynchronous MediaCodec queue under the device-specific rule and uses CINEFIRETV4KDiagnostics to capture player transitions/dropped frames **without logging stream URLs**. Do not expand an unbounded 300-second 4K buffer on a device with limited RAM. Buffer targets are not promises that a full temporal buffer fits the byte limit.

## Router/VPN is an independent potential bottleneck

A past OpenWrt Netgear WAX202 router carried Cloudflare WARP over WireGuard. One ~65-70Mb/s tunneled sample showed CPU idle only ~11-18%, whereas a ~59Mb/s LAN transfer with no VPN had a ~93% idle sample. WAN link negotiated 100Mb/s, despite LAN Gigabit support. This indicates that VPN processing and WAN negotiation can limit headroom. However short VPN-routed high-bitrate samples still succeeded: router saturation was NOT definitively established as the single root cause of the specific stuttering film.

The user later experimented with WARP on the TV and disabled VPN on the router; the October 22 state is not current by default. No forced VPN-disconnect kill-switch/no-leak test was conclusively completed in those experiments. NEVER assume VPN routing, privacy status, or network configuration from this app repository. Do not change router/firewall/VPN for visual UI tasks.

## Next diagnostic protocol

1. Reproduce same video/variant on same device with CINEFIRETV and comparator, in a controlled interval. PC playback is a useful but different hardware comparison.
2. Collect stream bitrate incl. burstiness, container, codec, fps, DV/HDR metadata, audio profile, resolution and frame cadence.
3. Record Media3 STATE_READY/BUFFERING transitions, buffered duration, dropped frames, renderer/decoder ID, app PSS and available RAM.
4. Inspect whether bytes stop arriving, or decoder drops frames without buffering. Do not assume one from visible stutter alone.
5. Compare Wi-Fi LAN sample, WAN public sample and source variant; evaluate router/VPN separately.
6. Use no persistent background player/video preview while 4K is fullscreen; avoid image decode spikes and simultaneous MultiView codec allocation.
7. A potential conservative historical operating choice for a constrained WAX202/WARP path was a compatible 4K HEVC/HDR10 variant averaging ~15-25Mb/s with moderate peaks. **Not a guaranteed bitrate ceiling** and not a rule to silently transcode/limit every stream.
8. Document before/after timing and trust the actual reproduced evidence, not a made-up network speed metric.

## Multiview implications

Two-pane Multiview was used successfully in user testing. Three/four panes are proposed only after resource admission checks (MediaCodec allocations, memory, source connection limits, CPU/thermal, bandwidth), one audible pane and graceful fallback. Do not claim four 4K decoders are feasible because a PC can play 8K.

## Historical local provenance, not to copy wholesale

Private reports: player-comparison/DIAGNOSTICO-CONCLUSIVO-4K-20261022.md and cinefiretv-production-20261021/CINEFIRETV-4K-FIX-20261022.md. They contain local equipment context and may include network identifiers. Keep only redacted conclusions in Git.
