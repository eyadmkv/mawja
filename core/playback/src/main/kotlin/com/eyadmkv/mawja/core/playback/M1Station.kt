package com.eyadmkv.mawja.core.playback

import com.eyadmkv.mawja.core.model.Station

/**
 * M1 scaffolding only: one real station, so playback can be proven end to end before the
 * directory exists.
 *
 * Radio 9090, 90.9 FM, Cairo. Chosen because it is a real Egyptian FM station with a stable
 * public HTTPS stream (no expiring token, no redirect) that answers 200 with audio/mpeg and an
 * icy-name of "90.90 FM Radio Egypt".
 *
 * M2 replaces this with the Radio Browser directory (docs/DATA_SOURCES.md); nothing else in the
 * app knows this constant exists.
 */
val M1Station = Station(
    id = "mawja-m1-radio-9090",
    name = "Radio 9090",
    streamUrl = "https://9090streaming.mobtada.com/9090FMEGYPT",
    countryCode = "EG",
)
