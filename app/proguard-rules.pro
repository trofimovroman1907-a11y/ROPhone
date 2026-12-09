# Android discovers telecom services and activities from the manifest.
# Keep service entry points explicit for release builds.
-keep class com.rophone.dialer.telecom.ROPhoneInCallService { *; }
-keep class com.rophone.dialer.telecom.ROPhoneScreeningService { *; }
