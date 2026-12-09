# Galaxy A36 5G device test checklist

Run this checklist on the actual device after installing a successful debug APK. Do not treat an emulator-only build as proof of carrier functionality.

## Setup
- [ ] Confirm Android version and One UI version in Settings → About phone → Software information.
- [ ] Install ROPhone and set it as the default phone app.
- [ ] Grant Contacts, Call Log, and Phone State permissions.
- [ ] Confirm the system can return the app to Samsung Phone if ROPhone is removed from the default-dialer role.

## Core telephony
- [ ] Place a regular outgoing call from the keypad.
- [ ] Receive a call while the phone is unlocked.
- [ ] Receive a call while the screen is locked.
- [ ] Answer and reject calls.
- [ ] Mute/unmute and toggle speakerphone.
- [ ] Hold and resume a call where the carrier/device supports it.
- [ ] Verify Bluetooth headset audio routing.
- [ ] Check call waiting with a second incoming call if supported by the carrier.
- [ ] Confirm emergency calls are handed to the preloaded system dialer.

## SIM cards
- [ ] Test with one active SIM.
- [ ] Test with two active SIMs, if the device has two configured voice accounts.
- [ ] Select SIM 1 and SIM 2 for outgoing calls.
- [ ] Enable “Запомнить выбор” and verify the preference persists.
- [ ] Clear the preferred SIM in Android settings and retest.

## Contacts and history
- [ ] Read contacts and contact photos.
- [ ] Add, edit, favorite, and delete a test contact.
- [ ] Verify call history filters and search.
- [ ] Delete a test call-log record only after confirming the permission prompt.

## Blocking
- [ ] Enable ROPhone as the call-screening app if Android offers the role.
- [ ] Add a test number to the blocked list.
- [ ] Confirm the number is rejected and the call log/notification behavior is correct.
- [ ] Remove the test number and confirm calls are allowed again.

## Regression
- [ ] Restart the phone and verify the default-dialer role remains assigned.
- [ ] Switch light/dark/system themes.
- [ ] Test with battery saver enabled.
- [ ] Confirm the Samsung dialer can be selected again as default.
