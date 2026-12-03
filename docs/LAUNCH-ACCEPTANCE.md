# G Phone launch acceptance

Status: NOT CERTIFIED. Record commit, APK hash, device/OS, carrier, evidence and outcome for every check. An unchecked box is not a pass.

- [ ] CI clean build: compile Java, assemble debug APK and release bundle; verify package/version and APK signature; install/upgrade prior actual APK without data loss.
- [ ] Samsung Android 15 and at least one Tecno/Infinix or other dual-SIM physical handset: grant/deny/revoke default dialer role and permissions; no crash. Verify no SIM, single SIM, dual SIM, eSIM if supported, and SIM changes. Only present subscriptions displayed; unavailable numbers explicitly labeled.
- [ ] With two consenting test phones: outgoing/incoming, screen locked/off, answer/reject/hang up, missed calls, notification fallback when full-screen access denied, return to ongoing call, audio routes, mute, DTMF, add/hold/swap/retrieve/conference where carrier supports it. Emergency route review using authorized test procedures only; never call emergency services for routine testing.
- [ ] SIM-specific USSD balance query and interactive menu on each test SIM; capture result or explicit carrier failure; no unintended wrong-SIM execution. Review each supported region's sources for correctness, date and safety; unverified codes not claimed as verified.
- [ ] Contacts, call history, favorites, export/import, caller photos, private notification content, role loss and process death; ensure no private call records or photos in logs or analytics.
- [ ] Compare actual screenshots and interaction recordings to approved design. Test compact display, large font, accessibility, 16 palettes, four keypad materials, all control modes, contact/default pictures and reduced motion. Palette count is not proof of 16 complete 3D designs.
- [ ] Confirm support/contact and privacy notice, permissions disclosure, store eligibility and signed release artifacts. Ads only if configured and tested: no ads on ringing, emergency, active call or permission screens; do not share phone numbers, contacts or logs with ad SDKs.

Record failures and fix before release. Do not mark any check passed solely because source compiles.
