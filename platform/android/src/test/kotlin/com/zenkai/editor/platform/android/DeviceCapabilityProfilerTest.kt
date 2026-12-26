package com.zenkai.editor.platform.android

import org.junit.Assert.assertEquals
import org.junit.Test

class DeviceCapabilityProfilerTest {

    @Test
    fun tierClassificationUsesRealRamAndCodecCapabilities() {
        assertEquals(
            PerformanceTier.FLAGSHIP,
            DeviceCapabilityProfiler.classifyTier(
                totalRamMb = 12_000L,
                supports4kExport = true,
                hasHevcHwEncoder = true,
            ),
        )
        assertEquals(
            PerformanceTier.MID_RANGE,
            DeviceCapabilityProfiler.classifyTier(
                totalRamMb = 6_000L,
                supports4kExport = false,
                hasHevcHwEncoder = true,
            ),
        )
        assertEquals(
            PerformanceTier.ENTRY,
            DeviceCapabilityProfiler.classifyTier(
                totalRamMb = 3_000L,
                supports4kExport = false,
                hasHevcHwEncoder = false,
            ),
        )
    }
}
