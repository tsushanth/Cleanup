# SmartSpace (com.kreativekoala.smartspace) Play releases

## 2026-12-19 Android 1.1.9 (18) submitted to Play production

- Full rollout requested with ERROR_IF_IN_REVIEW. The production track returned completed for build 18. Google review and storefront availability are separate.
- In-app feedback question from #42, commit `e24f03bdd7`, tag `play/1.1.9-18`.
- Bundle SHA-256 `adb8be0d4b35a861834a9baa30331a2a50fde4fd03e4f97238b0c05b99382169`.
- S22 release launch passed. Separate debug QA seeded five successes at home. Verified the test response in app_feedback and removed it by ID. No matching rows remained.

## Android 1.1.8 (17) 2026-12-18: production completed 100%, sent for review (exit and check-in questions)
- Source: origin/main `b5fbc5e` (PR #36, merged on top of 25ad96e so it includes #38), tag `play/1.1.8-17`. Built from main under the build lock after `:ratingkit:clean`, `:app:testDebugUnitTest :app:bundleRelease --no-build-cache`: 49 tests, 0 failures. AAB sha256 `24f8d69cf8ac5d5e067f45dc2db5a6a83de9d3e390033651dd8d85dbd1e2be7d` (Play returned the same). Upload certificate ED:D1:37:83:...:52:F7. BuildConfig differs from Play's 1.1.7 (16) universal APK only in VERSION_CODE, VERSION_NAME and the new EXIT_FEEDBACK_KEY (sha256 prefix cd8367364318, matches the registered app).
- Content: exit and check-in questions through UserSignalKit-Android (owner request 2026-12-18): Settings > Send feedback (after Rate us, always opens); "Welcome back. What kept you away?" once after 14+ days away, 25 s into the session. Answers go to Supabase ScribeAI `app_lifecycle.feedback`, app `smartspace`, with no install id and no file data; an optional note. English only (i18n baseline accepted). Plus #38 (a cleanup that removed nothing is not an error).
- Play: the owner approved restarting 1.1.7 (16)'s review. Play refused `changesNotSentForReview=true` ("Changes are sent for review automatically"), so the edit was committed with `changesInReviewBehavior=CANCEL_IN_REVIEW_AND_SUBMIT`. Read-back: production `1.1.8 (17)` completed, the only production release; internal `1.1.8 (17)` completed (replaces the 0.99 internal 1.1.6). The coordinator was told at once so the saved Data safety change (crash logs, diagnostics, plus feedback answers: App activity > Other user-generated content and App interactions, collected, not shared, optional) and trader status go out from Publishing overview.
- Release note (en-US, translated into the other 28 listing languages with claude-test.sh, no API key; drafted by the outreach agent from shipped changes): "Cleanup no longer stops after 5 uses when Pro is not available. Video compression now really shrinks videos and saves a new copy, keeping your original. Fixed a crash on Android 8 and 9 when opening Downloads. Privacy, Terms and Rate Us work again in Settings. Added Traditional Chinese (Taiwan, Hong Kong). Also new: a short, optional question to tell us what is not working."
- claudevin deploy-notes: nothing else riding. Not verified: the release build on a device. Rollback: fix forward as 18.

## 2026-12-18 Play store listing: en-US full description (saved unsent)
- Play store listing, en-US full description updated (saved unsent (changes in review), retried every 2 h by ~/.local/share/play-listing-retry/retry.py until 2026-12-31). Prior text of every locale and the exact change: docs/play-listing-history/2026-12-18-before.json and 2026-12-18-change.md. No build or track change.
- NOT applied yet (saved unsent): the commit returned CHANGES_ALREADY_IN_REVIEW (another release or change of this app was in Play review), so the edit was discarded without touching the review. The prepared change is retried every 2 hours from this Mac's crontab (~/.local/share/play-listing-retry/retry.py, log retry.log there) with ERROR_IF_IN_REVIEW until it commits or 2026-12-31; the prior text below is the base it applies to.
- Only the main store listing's en-US fullDescription was written (one short-lived edit, nothing else in it). Custom store listings were not touched.

## Android 1.1.7 (16) 2026-12-18: production completed 100% (uploaded straight to 100%, owner rule)
- Source: origin/main `ad3c748e6835f5c9ce5b687f3b39e90844ebe2c0` (PR #34), tag `play/1.1.7-16`. AAB sha256 `6f5c96b811a8178900d09151a6e9737baa045dbb85f5c7940811c27ce74b8a6d` (Play returned the same). Signed with the upload key (certificate SHA-256 ED:D1:37:83:...:52:F7, jarsigner "jar verified"). Play edit 13779623640623929719; read-back: production 1.1.7 (16) completed, the only production release.
- Content: crash and failure reports to app-failure-reporter as `smartspace-android` (owner approved 2026-12-18 with the privacy paragraph, kreative-koala-legal #58, live before this upload). Crash message and stack keep only exception class names and stack frames; handled failures (Archive file, Archive sign-in, Add to vault, Restore from vault, Compress video, Purchase, Acknowledge purchase) send a fixed text with the exception class or Play Billing code; archive API 5xx with item ids replaced, no query. Never photos, videos, contacts, file names, contents or paths. Test Lab / pre-launch devices tagged `test_lab=true`. No other change since play/1.1.6-15 (docs only). Manifest unchanged.
- Build: clean worktree at that commit, `:app:testDebugUnitTest :app:assembleDebug :app:bundleRelease --no-daemon` (43 tests, 0 failures). The `:ratingkit` module's build directory was redirected to a private folder with a Gradle init script, because the shared RatingKit-Android checkout held classes compiled by another project with Kotlin 2.3 (the first attempt failed on them); sources are unchanged.
- Release note (en-US): "Stability: crash reports now reach us so we can fix problems faster. They never include your photos, videos, contacts or file names."
- Not done here: Play Data safety (Crash logs, Diagnostics) is for the owner in Play Console. Not verified: the release AAB on a device; the handled-failure paths.
- Rollback: re-upload 1.1.6 (15) cannot lower the versionCode; fix forward with 1.1.8, or halt is not possible on a completed release.

## Android 1.1.6 (15) 2026-12-16: production completed 100% (raised by the release-approvals engine on its normal 48 h ladder)
- Source: origin/main `029fec1`, tag `play/1.1.6-15`. AAB sha256 `d3c5cf87e0f2f9c528c636059363762859bad94c92072058e85924ba42c52906`. [ra-completed play/1.1.6-15]
- Every step of the rollout (time at each fraction, gate results, who changed it) is in the release-approvals ledger on the Mac mini; the earlier entry for this versionCode below records the internal upload and its checks.
## Android 1.1.6 (15) 2026-12-16: production inProgress 20% (staged by the release-approvals engine; 1.1.5 stays completed)
- Source: origin/main `029fec1`, tag `play/1.1.6-15`. AAB sha256 `d3c5cf87e0f2f9c528c636059363762859bad94c92072058e85924ba42c52906`. [ra-staged play/1.1.6-15]
- Every step of the rollout (time at each fraction, gate results, who changed it) is in the release-approvals ledger on the Mac mini; the earlier entry for this versionCode below records the internal upload and its checks.
## Android 1.1.5 (14) 2026-12-14: production completed 100% (raised by the release-approvals engine on its normal 48 h ladder)
- Source: origin/main `59075f5`, tag `play/1.1.5-14`. AAB sha256 `e892f6dc1e9b87a47378564a955f11963480d255eacbc2c4d9dcec4b8ac0a8a6`. [ra-completed play/1.1.5-14]
- Every step of the rollout (time at each fraction, gate results, who changed it) is in the release-approvals ledger on the Mac mini; the earlier entry for this versionCode below records the internal upload and its checks.
## Android 1.1.5 (14) 2026-12-11: production inProgress 20% (staged by the release-approvals engine; 1.1.4 stays completed)
- Source: origin/main `59075f5`, tag `play/1.1.5-14`. AAB sha256 `e892f6dc1e9b87a47378564a955f11963480d255eacbc2c4d9dcec4b8ac0a8a6`. [ra-staged play/1.1.5-14]
- Every step of the rollout (time at each fraction, gate results, who changed it) is in the release-approvals ledger on the Mac mini; the earlier entry for this versionCode below records the internal upload and its checks.
## 1.1.6 (15), 2026-12-03, internal track; queued for the release engine behind 1.1.5
- Built from origin/main 029fec1f3399f151814fe81466eb07de493c34a0 (#28; tag play/1.1.6-15), `android/`, `:app:bundleRelease`, unminified, jarsigner verified. RatingKit-Android c7509a0.
- AAB sha256 d3c5cf87e0f2f9c528c636059363762859bad94c92072058e85924ba42c52906. versionCode 15, targetSdk 36, minSdk 26. No manifest, permission or listing change. No release note sent.
- Video compression: before this build it saved nothing (the output was deleted), counted a free use anyway, and did not compress H.264 input (the stream was copied unchanged). Now it re-encodes, saves a copy that is at least 10% smaller as a new file in Movies/SmartSpace, counts one use per saved copy, and shows a result dialog. Originals are only read. The size estimates match the quality labels. The Compress tab is hidden on Android 8 and 9 (saving there would need a new permission).
- Privacy Policy and Terms of Service rows open https://kreativekoala.llc/privacy and https://kreativekoala.llc/terms.
- Unit tests: 36 tests, 0 failures. `lintDebug` passes.
- Reproduced first on the unchanged 1.1.5 tree (Android 14 emulator, debug): 50,061,314 byte input, 50,057,358 byte output captured before the app deleted it, nothing in the media library, free-usage count up by one, original unchanged.
- Emulator after the fix (debug): 47.7 MB to 23.8 MB at Medium and 14.2 MB at Low; a rotated portrait clip keeps its orientation; a low-bitrate clip and a corrupt file were not saved and not counted; repeating a video adds "(1)"; leaving the screen mid-run left no file and no count; SHA-256 of the originals unchanged; both legal rows open their pages.
- Emulator, this AAB re-signed with the debug key: one portrait clip compressed and saved, originals unchanged, both legal rows open, 0 FATAL.
- Not run on any physical device, or on Android 8 or 9. HDR and 4K sources were not tried.
- Track after commit (2026-12-03T19:24Z, read back via the Play API): internal 15 inProgress 0.99 next to 14 completed (Play allows one completed release per track, and 14 has to stay completed there for its queue entry). Production, beta and alpha unchanged.
- Release engine: queued in tsushanth/release-approvals; it goes to production at 20% after 1.1.5 (14) is completed.
- Rollback: remove this queue entry before it is staged. 1.1.6 contains all of 1.1.5, so removing only the 1.1.5 entry would let 1.1.6 go next; `touch ~/.release-approvals/STOP-smartspace` on the mini pauses the whole app.

## 1.1.5 (14), 2026-12-03, internal track; queued for the release engine
- Built from origin/main 59075f51837017a36cddda7cf5bcb13617fdc4bd (#26; tag play/1.1.5-14), `android/`, `:app:bundleRelease`, unminified, jarsigner verified.
- AAB sha256 e892f6dc1e9b87a47378564a955f11963480d255eacbc2c4d9dcec4b8ac0a8a6. versionCode 14, targetSdk 36, minSdk 26. No manifest or permission change in this release.
- Content: the in-app review ask works (it was never called) through the shared RatingKit library (master c7509a0) with default thresholds (2 successful cleanups, 2 days since first open, 3 asks, 60/120 days). The Rate Us row opens the store listing. Review events go to the device log (`adb logcat -s RatingEvents`); the app has no analytics service.
- Unit tests: 29 tests, 0 failures.
- Emulator (Android 14, no Play Store, debug build): deleting a screenshot gave rating_moment then blocked too_early; with the first-open date aged 3 days the next delete gave rating_eligible then rating_request_failed (no Play Store on the image). Rate Us opened the Play URL.
- Pixel 9 Pro: this AAB, re-signed with the debug key by bundletool, installed in place over the debug 1.1.1 (10) build (data kept): cold start, Home, Photos, Settings; Rate Us opened the SmartSpace listing in Play; 0 FATAL or ANR. No delete action was run on the phone. The review card itself was not seen anywhere.
- Track after commit (read back via the Play API): internal 14. Production unchanged (13 at 20%, 11 completed); beta and alpha stay on 13.
- Release engine: queued in tsushanth/release-approvals; it goes to production at 20% after 1.1.4 (13) is completed.
- Rollback: remove the queue entry (or `touch ~/.release-approvals/STOP-smartspace` on the mini) before it is staged.

## 1.1.4 (13), 2026-12-02, production at 20%
- Built from origin/main 49f1c55132e655db37c85cca4465af2c441092e7 (#24, version bump only on top of #22; tag play/1.1.4-13), `android/`, `:app:bundleRelease`, unminified, jarsigner verified.
- AAB sha256 bca1a2a84f7a739b90c2a0129986382f20793da06b3bdefc2dd5cb8f799f5f45. versionCode 13, targetSdk 36, minSdk 26. Manifest permissions are the same as 1.1.3 (source unchanged apart from #22 and the version bump).
- Content (#22): Android 8 and 9 no longer crash on Downloads. `MediaStore.Downloads` exists from Android 10, so the Downloads chip and card are hidden below it and the scan returns nothing there. Affects 1.1.3 and earlier.
- Unit tests: 27 tests, 0 failures (includes `DownloadCleanupServiceTest`, Robolectric SDK 26, 28 and 29). The shipped dex of `DownloadCleanupService.scan` contains the `Build.VERSION.SDK_INT` guard.
- Earlier check on the debug build (Android 9 emulator): before the fix, opening Downloads closed the app with `NoClassDefFoundError: android/provider/MediaStore$Downloads`; after, neither entry point is shown, APK Files opens, no crash. `lintDebug` still fails with 18 `UnsafeOptInUsageError` in `VideoCompressionService.kt` (unchanged).
- NOT verified on this release AAB: any device or emulator run. The Pixel carries a debug-signed build, so the upload-signed AAB cannot be installed over it without an uninstall, and no Android 8/9 emulator exists locally. Android 8 was never run on an emulator.
- Track after commit (2026-12-02 about 20:05Z): production 1.1.4 [13] inProgress 0.2; 1.1.2 [11] completed; beta, alpha and internal moved to 13. Release note (en-US only, as before): "Fixed a crash on Android 8 and 9 when opening Downloads cleanup. Downloads cleanup is now offered on Android 10 and later."
- Rollback: halt the rollout, or re-upload versionCode 11 as the completed release via the Play API.

## 1.1.3 (12), 2026-11-25, production at 20%
- Halted on production at 50% on 2026-12-02 at 20:04Z (owner decision, in their words: "Halt 1.1.3, then stage 1.1.4"; the usual rule of never halting a release was lifted for this release only). Reason: 1.1.3 and earlier crash on Android 8 and 9 when opening Downloads (see 1.1.4). Play accepts only one staged release per track and rejected a halted plus an inProgress release together ("Too many staged releases"), so 1.1.4 was committed about a minute later and replaced 1.1.3 on the production track. Users who already have 1.1.3 keep it; Play updates them to 1.1.4 as that rollout widens. 1.1.3 was never at 100%.
- The release engine on the Mac mini keeps `blocked_versions` SmartSpace vc12; vc13 is not affected.
- Built from origin/main 0e2e3478b95ae00222e6a241f5c913b9c11d22c3 (#20, version bump only on top of #19; tag play/1.1.3-12), `android/`, `:app:bundleRelease`, unminified, jarsigner verified.
- AAB sha256 606402ef82d937a5d7df4d14c75fabaeefcfd9fa94e27664a4926b754cde7527. targetSdk 36, Play Billing 8.0.0, no permission added compared with the Play-generated APK of 11.
- Unit tests: 24 pass. `lintDebug` FAILS with 19 errors, all in files unchanged since 1.1.2: 18 `UnsafeOptInUsageError` in `VideoCompressionService.kt` and 1 `NewApi` in `DownloadCleanupService.kt` line 64 (`MediaStore.Downloads` needs API 29, minSdk is 26: that path would fail on Android 8 and 9). Not fixed.
- NOT verified: any device run, including the post-limit cleanup and the hidden entry points.
- Track after commit: production 1.1.3 [12] inProgress 0.2; 1.1.2 [11] completed; beta, alpha and internal moved to 12.
- Release note (en-US): "Cleanup is no longer blocked after the free actions. The cloud archive and upgrade options, which did not work, are no longer shown."
- Content: #19.
- Store listing, same day: in all 29 Play listing locales the "Cloud Archive" block and the "Free to start / Pro unlocks unlimited cleanups" section were removed (full description only; titles, short descriptions and video unchanged; read back). The text before the change is in `docs/play-listing-2026-11-25/before.json`. The 13 locales mirrored under `android/fastlane/metadata` now equal the live text (the mirror was slightly stale before).
- Rollback: halt the rollout, or re-upload versionCode 11 as the completed release via the Play API; restore the listing from the saved file.

## 1.1.2 (11), 2026-11-23, production at 20%
- Built from origin/main 090112b0b47f29f6646b87860851cd1105ee70ee (tag play/1.1.2-11), `android/`, `:app:bundleRelease`, unminified, jarsigner verified.
- AAB sha256 f6da817fdba7794e6a128e05df7d596647d867bf9a9289dea7a617f6dabea8d7
- Unit tests: 19 pass (StringResourcesTest, NoHardcodedUiStringsTest, ByteFormatterTest, ArchiveErrorMapperTest).
- Device test (Pixel 9 Pro, debug build of the same tree with a side-by-side applicationIdSuffix, per-app language zh-TW, zh-HK, zh-CN, es, en): onboarding, home, settings and paywall render in the right script and wording (zh-TW Traditional/Taiwan terms, zh-HK Hong Kong terms such as 設置/視頻/聯繫人, zh-CN still Simplified), storage sizes show correct units ("105.4 GB"), no FATAL/ANR. No clean/delete/archive action was run; permission prompts were skipped.
- Track after commit: production 1.1.2 [11] inProgress 0.2; 1.1.1 [10] completed.
- Content: Traditional Chinese for Taiwan (zh-TW, script fallback b+zh+Hant) and Hong Kong (zh-HK), per-app language entries (PRs #15, #16). No server changes.
- Rollback: halt the rollout, or re-upload versionCode 10 as the completed release via the Play API.

## 1.1.1 (10), 2026-11-23, production at 20%
- Built from origin/main 82b788093f560c522b7d9219c6479582ed9c4853 (tag play/1.1.1-10), `android/`, `:app:bundleRelease`, unminified.
- AAB sha256 9d15cb127ddf8d04e751f15d2bf0e3646eb8e683f8f14940f45e730353774bc2
- Unit tests: 17 pass (StringResourcesTest, NoHardcodedUiStringsTest, ByteFormatterTest, ArchiveErrorMapperTest); backend `npm test` 2 pass.
- Device test (Pixel 9 Pro, debug build, per-app language es, de, ru): home storage sizes localized (es/de "105,7 GB", ru "105,7 ГБ"), Pro paywall translated, no FATAL/ANR. The archive screens need a Google sign-in and were not opened.
- Track after commit: production 1.1.1 [10] inProgress 0.2; 1.1.0 [9] completed.
- Content: archive tier/status/file-type text and plan sizes from string resources, locale-aware byte sizes (follows the per-app language), localized archive error messages mapped from backend error codes (PRs #11, #13).
- Rollback: halt the rollout, or re-upload versionCode 9 as the completed release via the Play API.

## Backend Lambdas (stack cleanup-archive, us-east-1, account 451115460668), 2026-11-23
- Code from origin/main d1d7368 (PR #11): every archive-*.js error response now carries a stable `code`; English `error` text unchanged.
- All 7 functions share one package. CodeSha256 before: ttrwY/e29BVHGUUkDMMCs2sjgHAh9sH7EKOBAvH1nC0= (LastModified 2026-02-16T20:49:45Z, S3 key 2e3c5a5c308c0577c6eb7a37c0717457 in the SAM managed bucket). After: vgc9iVYFvQDG4y/mxtJBA93yazmCnLuWkWukYVmG5h8= (s3://aws-sam-cli-managed-default-samclisourcebucket-i4ifkabmqxl1/cleanup-archive/cl-d1d7368-be073d895605.zip).
- Package = repo lambdas/ + package*.json + template.yml + the node_modules of the previous live package (dependencies unchanged).
- Deployed with `aws lambda update-function-code` per function, not CloudFormation: `sam` is broken locally and a CloudFormation changeset showed Api (swagger body) and IdentityPoolRoleAttachment modifications beyond the code change, so the stack was not updated. The stack still references the old S3 key; the next stack deploy must be reviewed (changeset first) and will point at its own package.
- Verified by invoking each function with an identity-less event: 400 with `{"error":"Missing user identity","code":"MISSING_IDENTITY"}`. The API itself needs Apple-sign-in Cognito credentials, so it was not called end to end.
- Rollback: `aws lambda update-function-code --function-name <name> --s3-bucket aws-sam-cli-managed-default-samclisourcebucket-i4ifkabmqxl1 --s3-key 2e3c5a5c308c0577c6eb7a37c0717457 --region us-east-1` for each of the 7 functions.

## 1.1.0 (9), 2026-11-16, production at 20%
- Built from origin/main 627d5e5ac44d410b7e3ea2f41137c7c9595407a4 (tag play/1.1.0-9), `android/`, `:app:bundleRelease`, unminified.
- AAB sha256 2a13bb122db656904cc08f940acbc240f9cdfca2d4fc9fdc0d6493f86d7bf0a9
- Unit tests: 6 pass. Lint: 19 errors, all pre-existing (MediaStore.Downloads API 29 in DownloadCleanupService, media3 opt-in in VideoCompressionService); not touched by this release.
- Track after commit: production 1.1.0 [9] inProgress 0.2; 1.0.6 [8] completed.
- Content: 26 translations (cs el fi hu ro sv uk new), per-app language list, paywall percent fix, plurals, Play Billing Library 8.0.0 (Play requires it).
- Rollback: halt the rollout, or re-upload versionCode 8 as the completed release via the Play API.
