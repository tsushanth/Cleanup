# SmartSpace Pro off sale (owner decision 2026-12-18)

Owner: "SmartSpace Pro is NOT meant to be on sale now." Checked 2026-12-18 ~21:45 PT, Android only (com.kreativekoala.smartspace).

## What was on sale

- Play subscriptions: none. `GET .../subscriptions` (also with `showArchived=true`) returns 204 empty; `cleanup_pro_monthly_999` and `cleanup_pro_yearly_2999` return 404. The same call for Audexa, ScribeAI and ListenAI returns their subscriptions, so the empty answer is real, not a permission gap.
- Play one-time products: none (`oneTimeProducts` 204 empty; the legacy `inappproducts` endpoint answers "migrate to the new publishing API").
- Archive products (`cleanup_archive_*`): not on Play either; the archive feature is off (`FeatureAvailability.CLOUD_ARCHIVE = false`).
- RevenueCat: no SmartSpace app in project proj83f86ab8 (only ListenAI/ReadAloud apps).
- Backend (cleanup-archive Lambdas): no purchase or entitlement handling.

## Buyers

- 0. No product has ever existed on Play for this package (Play does not let a purchased subscription be deleted, and none are archived). Voided purchases (`type=1`, subscriptions and in-app): empty.

## What was deactivated

- Nothing on Play: there are no base plans or products to deactivate.
- The app already hides every paywall and upsell when Play returns no Pro product with an offer (`BillingManager.proOnSale`, from 1.1.3 on): no free limit, no paywall, no Settings "Upgrade to Pro", no winback. That is the remote switch: creating and activating a Pro base plan in Play turns them back on without a release. So keep the Pro products uncreated (or their base plans inactive) while Pro is off sale.
- Code change in this PR: the onboarding "All set!" page listed "5 free duplicate removals ... FREE" on every install, which implies a paid tier. It now shows only while `proOnSale` is true. Ships in the next release after 1.1.8 (17).

## Store listing

- Snapshot of all 29 locales before any change: `~/Documents/GitHub/_play-listing-snapshots/2026-12-18/smartspace-com.kreativekoala.smartspace-before-pro-removal.json`.
- No Pro or paid wording in any locale's title, short or full description (the "Pro unlocks unlimited cleanups" section was removed on 2026-11-25). No listing edit was made, so the 1.1.8 review was not touched.
- Remaining Pro wording on the store page: the 1.1.8 (17) release note, "Cleanup no longer stops after 5 uses when Pro is not available." It is part of the release in review, so it was left alone; the next release's note replaces it (write that note without "Pro").
