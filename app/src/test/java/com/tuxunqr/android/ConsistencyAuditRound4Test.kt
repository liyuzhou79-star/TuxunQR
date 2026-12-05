package com.tuxunqr.android

import com.tuxunqr.android.data.SettingsStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.119 consistency audit, round 4: the store-key partition.
 * Every preference key the settings store uses must be
 * classified — either it travels in the full backup's settings
 * snapshot, or it is on the documented exclusion list with a
 * reason. A future setting added without classification turns
 * this test red first, which is the point: the v1.0.20 audit
 * pinned the snapshot's shape, this one pins the boundary
 * around it.
 *
 * The batch 34–37 additions are all on the carried side:
 * auto_open_payment_code (v1.0.105) is the newest, and its
 * snapshot round trip is pinned in ConsistencyAuditTest.
 */
class ConsistencyAuditRound4Test {

    /** Store keys whose values the settings snapshot carries. */
    private val carried = setOf(
        "theme", "vibrate_on_scan", "sound_on_scan", "invert_scan",
        "auto_copy_on_scan", "auto_open_url_on_scan",
        "continuous_auto_save", "viewfinder_size",
        "auto_torch_on_low_light", "default_ec_level",
        "keep_screen_on_scan", "power_save_scan",
        "start_destination", "appearance_mode",
        "continuous_dedupe_once", "auto_open_payment_code",
        "language",
        "ui_style"
    )

    /**
     * Store keys that deliberately stay out of the snapshot:
     * - create_draft_json: a half-typed draft is not worth
     *   moving (v1.0.16 design rule);
     * - create_templates_json: templates travel in the backup
     *   root's own block, not inside the settings block;
     * - permissions_intro_done / permissions_declined:
     *   permission state belongs to the device that was asked;
     * - recent_create_types / scan_continuous /
     *   scan_front_camera: on-device habits (v1.0.63 rule for
     *   recent types; the scan-memory pair follows the same
     *   rule, classified in this audit).
     */
    private val excluded = setOf(
        "create_draft_json", "create_templates_json",
        "permissions_intro_done", "permissions_declined",
        "recent_create_types", "scan_continuous",
        "scan_front_camera"
    )

    @Test
    fun everyStoreKeyIsClassifiedExactlyOnce() {
        assertTrue(carried.intersect(excluded).isEmpty())
        assertEquals(18, carried.size)
        assertEquals(7, excluded.size)
        assertEquals(SettingsStore.KNOWN_KEYS, carried union excluded)
    }
}
