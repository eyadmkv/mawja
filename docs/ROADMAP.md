# Roadmap

- [x] **M0 Setup:** modules, version catalog, theme, CI build
- [ ] **M1 Sound:** Media3 service, notification, one hardcoded station
- [ ] **M2 Directory:** Radio Browser, Room cache, Home, Search
  - Rewind in the live stream: a rolling buffer in memory, 5 minutes (64 kbps is about 2.4 MB), 30 s steps back, no forward. It dies with the process. When the playhead would fall out of the window it jumps back to live, and a LIVE pill in the player is the one-tap way back to now.
- [ ] **M3 Player:** mini player, Now Playing, transitions
- [ ] **M4 Daily use:** favorites, sleep timer, settings, Arabic
- [ ] **M5 Release 1.0:** accessibility audit, performance, signed APK, register for limited distribution
- [ ] **M6:** custom URL, widget, Android Auto, backup
- [ ] **M7:** alarm, podcasts
