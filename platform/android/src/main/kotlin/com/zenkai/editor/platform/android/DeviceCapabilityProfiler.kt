package com.zenkai.editor.platform.android

import android.app.ActivityManager
import android.content.Context
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaFormat
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs

enum class CodecType(val mimeType: String, val displayName: String) {
    H264(MediaFormat.MIMETYPE_VIDEO_AVC, "H.264 / AVC"),
    H265(MediaFormat.MIMETYPE_VIDEO_HEVC, "H.265 / HEVC"),
    AV1("video/av01", "AV1"),
    VP9(MediaFormat.MIMETYPE_VIDEO_VP9, "VP9"),
}

enum class ThermalState {
    NORMAL,
    LIGHT,
    MODERATE,
    SEVERE,
    CRITICAL,
    UNKNOWN,
}

enum class PerformanceTier {
    ENTRY,
    MID_RANGE,
    FLAGSHIP,
}

data class CodecCapability(
    val codec: CodecType,
    val hasHardwareDecoder: Boolean,
    val hasSoftwareDecoder: Boolean,
    val hasHardwareEncoder: Boolean,
    val hasSoftwareEncoder: Boolean,
    val maxDecodeWidth: Int,
    val maxDecodeHeight: Int,
    val maxEncodeWidth: Int,
    val maxEncodeHeight: Int,
    val maxDecodeFpsAt1080p: Int,
    val supports10BitHdr: Boolean,
)

data class DeviceCapabilityProfile(
    val manufacturer: String,
    val model: String,
    val androidVersion: String,
    val apiLevel: Int,
    val totalRamMb: Long,
    val availableRamMb: Long,
    val availableStorageMb: Long,
    val cpuCores: Int,
    val thermalState: ThermalState,
    val isBatterySaverOn: Boolean,
    val codecs: List<CodecCapability>,
    val supports4kExport: Boolean,
    val supportsHdr10Pipeline: Boolean,
    val recommendedPreviewHeight: Int,
    val performanceTier: PerformanceTier,
)

/**
 * Inspects real hardware codec, memory, storage, and thermal capabilities on the device.
 * Never infers capability from SoC marketing names.
 */
object DeviceCapabilityProfiler {

    fun probe(context: Context): DeviceCapabilityProfile {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val totalRamMb = memInfo.totalMem / (1024L * 1024L)
        val availRamMb = memInfo.availMem / (1024L * 1024L)

        val storageMb = runCatching {
            val stat = StatFs(Environment.getDataDirectory().path)
            stat.availableBytes / (1024L * 1024L)
        }.getOrDefault(0L)

        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val thermalState = readThermalState(pm)
        val batterySaver = pm?.isPowerSaveMode == true

        val codecInfos = runCatching {
            MediaCodecList(MediaCodecList.ALL_CODECS).codecInfos.toList()
        }.getOrDefault(emptyList())

        val capabilities = CodecType.entries.map { type ->
            probeCodec(type, codecInfos)
        }

        val supports4kExport = capabilities.any {
            it.hasHardwareEncoder && it.maxEncodeWidth >= 3840 && it.maxEncodeHeight >= 2160
        }
        val supportsHdr10 = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            capabilities.any { it.codec == CodecType.H265 && it.hasHardwareEncoder && it.supports10BitHdr }

        val tier = classifyTier(
            totalRamMb = totalRamMb,
            supports4kExport = supports4kExport,
            hasHevcHwEncoder = capabilities.any { it.codec == CodecType.H265 && it.hasHardwareEncoder },
        )

        val recommendedPreviewHeight = when {
            thermalState == ThermalState.SEVERE || thermalState == ThermalState.CRITICAL -> 540
            tier == PerformanceTier.ENTRY -> 540
            tier == PerformanceTier.MID_RANGE -> 720
            else -> 1080
        }

        return DeviceCapabilityProfile(
            manufacturer = Build.MANUFACTURER.orEmpty(),
            model = Build.MODEL.orEmpty(),
            androidVersion = Build.VERSION.RELEASE.orEmpty(),
            apiLevel = Build.VERSION.SDK_INT,
            totalRamMb = totalRamMb,
            availableRamMb = availRamMb,
            availableStorageMb = storageMb,
            cpuCores = Runtime.getRuntime().availableProcessors(),
            thermalState = thermalState,
            isBatterySaverOn = batterySaver,
            codecs = capabilities,
            supports4kExport = supports4kExport,
            supportsHdr10Pipeline = supportsHdr10,
            recommendedPreviewHeight = recommendedPreviewHeight,
            performanceTier = tier,
        )
    }

    internal fun classifyTier(
        totalRamMb: Long,
        supports4kExport: Boolean,
        hasHevcHwEncoder: Boolean,
    ): PerformanceTier = when {
        totalRamMb >= 7500L && supports4kExport && hasHevcHwEncoder -> PerformanceTier.FLAGSHIP
        totalRamMb >= 3800L && hasHevcHwEncoder -> PerformanceTier.MID_RANGE
        else -> PerformanceTier.ENTRY
    }

    private fun readThermalState(pm: PowerManager?): ThermalState {
        if (pm == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return ThermalState.UNKNOWN
        return when (pm.currentThermalStatus) {
            PowerManager.THERMAL_STATUS_NONE -> ThermalState.NORMAL
            PowerManager.THERMAL_STATUS_LIGHT -> ThermalState.LIGHT
            PowerManager.THERMAL_STATUS_MODERATE -> ThermalState.MODERATE
            PowerManager.THERMAL_STATUS_SEVERE -> ThermalState.SEVERE
            PowerManager.THERMAL_STATUS_CRITICAL,
            PowerManager.THERMAL_STATUS_EMERGENCY,
            PowerManager.THERMAL_STATUS_SHUTDOWN,
            -> ThermalState.CRITICAL
            else -> ThermalState.UNKNOWN
        }
    }

    private fun probeCodec(type: CodecType, codecInfos: List<MediaCodecInfo>): CodecCapability {
        var hwDec = false
        var swDec = false
        var hwEnc = false
        var swEnc = false
        var maxDecW = 0
        var maxDecH = 0
        var maxEncW = 0
        var maxEncH = 0
        var maxFps1080p = 0
        var hdr10 = false

        for (info in codecInfos) {
            if (!info.supportedTypes.any { it.equals(type.mimeType, ignoreCase = true) }) continue
            val isHardware = isHardwareAccelerated(info)
            val caps = runCatching { info.getCapabilitiesForType(type.mimeType) }.getOrNull() ?: continue
            val videoCaps = caps.videoCapabilities ?: continue

            val w = videoCaps.supportedWidths.upper
            val h = videoCaps.supportedHeights.upper

            if (info.isEncoder) {
                if (isHardware) hwEnc = true else swEnc = true
                if (w * h > maxEncW * maxEncH) {
                    maxEncW = w
                    maxEncH = h
                }
            } else {
                if (isHardware) hwDec = true else swDec = true
                if (w * h > maxDecW * maxDecH) {
                    maxDecW = w
                    maxDecH = h
                }
                if (videoCaps.isSizeSupported(1920, 1080)) {
                    val fps = runCatching {
                        videoCaps.getSupportedFrameRatesFor(1920, 1080).upper.toInt()
                    }.getOrDefault(0)
                    if (fps > maxFps1080p) maxFps1080p = fps
                }
            }

            if (type == CodecType.H265) {
                val has10BitProfile = caps.profileLevels.any {
                    it.profile == MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10 ||
                        it.profile == MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10HDR10 ||
                        (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                            it.profile == MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10HDR10Plus)
                }
                if (has10BitProfile) hdr10 = true
            }
        }

        return CodecCapability(
            codec = type,
            hasHardwareDecoder = hwDec,
            hasSoftwareDecoder = swDec,
            hasHardwareEncoder = hwEnc,
            hasSoftwareEncoder = swEnc,
            maxDecodeWidth = maxDecW,
            maxDecodeHeight = maxDecH,
            maxEncodeWidth = maxEncW,
            maxEncodeHeight = maxEncH,
            maxDecodeFpsAt1080p = maxFps1080p,
            supports10BitHdr = hdr10,
        )
    }

    private fun isHardwareAccelerated(info: MediaCodecInfo): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return info.isHardwareAccelerated
        }
        val name = info.name.lowercase()
        return !name.startsWith("omx.google.") &&
            !name.startsWith("c2.android.") &&
            !name.contains(".sw.")
    }
}
