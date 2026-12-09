# Feature implementation status

| Feature | Project status | Requires device/carrier verification |
|---|---|---|
| Default dialer role and dial intent | First-run setup requests the role before showing the dialer | Yes; confirm ROPhone is selected in Android |
| Telecom in-call service | Implemented | Yes |
| Outgoing calls through TelecomManager | Implemented | Yes |
| Incoming and ongoing call UI | Implemented | Yes |
| Contacts list and search | Implemented | Yes |
| Add/edit/delete contacts | Implemented | Yes |
| Favorite contacts | Implemented | Yes |
| Call history and filters | Stored in ROPhone private SQLite database from Telecom call events | Yes; verify incoming, missed, outgoing, reboot persistence |
| Call history deletion | Deletes only ROPhone-owned records | Yes |
| Multi-SIM choice and saved preference | Implemented using available call-capable phone accounts | Yes |
| Number block list | Local storage implemented | Yes; Android call-screening role must be granted |
| Bluetooth audio | Uses system telecom audio routing | Yes |
| Call waveform | Decorative animation, not audio analysis | No audio capture is attempted |
| Live call captions | Not implemented | Needs a separate feasibility review |

The app no longer requests READ_CALL_LOG or WRITE_CALL_LOG. New call records are written to the private ROPhone database by ROPhoneInCallService. Existing historical entries from the Samsung/system call log are not imported automatically.

“Implemented” means code is present. It is not a claim that the feature has already passed testing on a physical Samsung device.
