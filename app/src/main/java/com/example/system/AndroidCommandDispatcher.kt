package com.example.system

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.view.KeyEvent
import com.example.model.DeviceActionProposal
import com.example.model.DeviceActionType
import com.example.service.UltronAccessibilityService

data class ActionExecutionResult(
    val success: Boolean,
    val message: String,
    val torchState: Boolean? = null
)

class AndroidCommandDispatcher(private val context: Context) {

    fun execute(proposal: DeviceActionProposal): ActionExecutionResult {
        return when (proposal.type) {
            DeviceActionType.NONE -> ActionExecutionResult(false, "No action specified.")
            DeviceActionType.TOGGLE_TORCH_ON -> setTorch(true)
            DeviceActionType.TOGGLE_TORCH_OFF -> setTorch(false)
            DeviceActionType.OPEN_CAMERA -> launchCamera(isVideo = false)
            DeviceActionType.OPEN_VIDEO_CAMERA -> launchCamera(isVideo = true)
            DeviceActionType.OPEN_GALLERY -> launchCategoryApp(Intent.CATEGORY_APP_GALLERY, "Gallery")
            DeviceActionType.OPEN_CALCULATOR -> launchCategoryApp(Intent.CATEGORY_APP_CALCULATOR, "Calculator")
            DeviceActionType.OPEN_CALENDAR -> launchCategoryApp(Intent.CATEGORY_APP_CALENDAR, "Calendar")
            DeviceActionType.OPEN_CLOCK -> launchSettings(AlarmClock.ACTION_SHOW_ALARMS, "Clock & Alarms")
            DeviceActionType.OPEN_CONTACTS -> launchCategoryApp(Intent.CATEGORY_APP_CONTACTS, "Contacts")
            DeviceActionType.OPEN_MESSAGES -> launchCategoryApp(Intent.CATEGORY_APP_MESSAGING, "Messages")
            DeviceActionType.OPEN_BROWSER -> launchCategoryApp(Intent.CATEGORY_APP_BROWSER, "Browser")
            DeviceActionType.OPEN_SETTINGS -> launchSettings(Settings.ACTION_SETTINGS, "Device Settings")
            DeviceActionType.OPEN_WIFI_SETTINGS -> launchSettingsPanel(
                panelAction = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    Settings.Panel.ACTION_WIFI
                } else {
                    Settings.ACTION_WIFI_SETTINGS
                },
                fallbackAction = Settings.ACTION_WIFI_SETTINGS,
                label = "Wi-Fi control panel"
            )
            DeviceActionType.OPEN_BLUETOOTH_SETTINGS -> launchSettings(
                Settings.ACTION_BLUETOOTH_SETTINGS,
                "Bluetooth settings"
            )
            DeviceActionType.OPEN_DISPLAY_SETTINGS -> launchSettings(
                Settings.ACTION_DISPLAY_SETTINGS,
                "Display settings"
            )
            DeviceActionType.OPEN_SOUND_SETTINGS -> launchSettings(
                Settings.ACTION_SOUND_SETTINGS,
                "Sound settings"
            )
            DeviceActionType.OPEN_BATTERY_SETTINGS -> launchSettings(
                Intent.ACTION_POWER_USAGE_SUMMARY,
                "Battery settings"
            )
            DeviceActionType.OPEN_HOTSPOT_SETTINGS -> launchSettings(
                Settings.ACTION_WIRELESS_SETTINGS,
                "Hotspot & wireless settings"
            )
            DeviceActionType.OPEN_LOCATION_SETTINGS -> launchSettings(
                Settings.ACTION_LOCATION_SOURCE_SETTINGS,
                "Location settings"
            )
            DeviceActionType.OPEN_AIRPLANE_SETTINGS -> launchSettings(
                Settings.ACTION_AIRPLANE_MODE_SETTINGS,
                "Airplane mode settings"
            )
            DeviceActionType.MUTE_MEDIA -> muteMedia()
            DeviceActionType.VOLUME_UP -> adjustMediaVolume(AudioManager.ADJUST_RAISE)
            DeviceActionType.VOLUME_DOWN -> adjustMediaVolume(AudioManager.ADJUST_LOWER)
            DeviceActionType.VOLUME_MAX -> setMaxMediaVolume()
            DeviceActionType.MEDIA_PLAY_PAUSE -> dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, "Toggled media playback.")
            DeviceActionType.MEDIA_NEXT -> dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT, "Skipped to next track.")
            DeviceActionType.MEDIA_PREVIOUS -> dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS, "Returned to previous track.")
            DeviceActionType.RINGER_NORMAL -> setRingerMode(AudioManager.RINGER_MODE_NORMAL, "Ringer set to Normal.")
            DeviceActionType.RINGER_VIBRATE -> setRingerMode(AudioManager.RINGER_MODE_VIBRATE, "Ringer set to Vibrate.")
            DeviceActionType.BRIGHTNESS_30 -> setBrightness(percent = 30, auto = false)
            DeviceActionType.BRIGHTNESS_80 -> setBrightness(percent = 80, auto = false)
            DeviceActionType.BRIGHTNESS_AUTO -> setBrightness(percent = 50, auto = true)
            DeviceActionType.SET_TIMER -> launchTimer(proposal.parameter)
            DeviceActionType.SET_ALARM -> launchAlarm(proposal.parameter)
            DeviceActionType.DIAL_NUMBER -> launchDialer(proposal.parameter)
            DeviceActionType.SEND_SMS -> launchSms(proposal.parameter)
            DeviceActionType.NAVIGATE_TO -> launchNavigation(proposal.parameter)
            DeviceActionType.PLAY_MEDIA_SEARCH -> launchMediaSearch(proposal.parameter)
            DeviceActionType.OPEN_APP -> launchNamedApp(proposal.parameter)
            DeviceActionType.OPEN_URL -> launchUrl(proposal.parameter)
            DeviceActionType.WEB_SEARCH -> launchWebSearch(proposal.parameter)
            DeviceActionType.WAKE_SCREEN -> wakeScreen()
            DeviceActionType.ACC_BACK -> runAccessibility { performBack() to "Navigated back." }
            DeviceActionType.ACC_HOME -> runAccessibility { performHome() to "Returned to Home screen." }
            DeviceActionType.ACC_RECENTS -> runAccessibility { performRecents() to "Opened Recent apps." }
            DeviceActionType.ACC_NOTIFICATIONS -> runAccessibility { openNotifications() to "Opened Notifications shade." }
            DeviceActionType.ACC_QUICK_SETTINGS -> runAccessibility { openQuickSettings() to "Opened Quick Settings." }
            DeviceActionType.ACC_TAKE_SCREENSHOT -> runAccessibility { takeScreenshotAction() to "Captured screenshot." }
            DeviceActionType.ACC_LOCK_SCREEN -> runAccessibility { lockScreenAction() to "Screen turned off and locked." }
            DeviceActionType.ACC_POWER_DIALOG -> runAccessibility { openPowerDialogAction() to "Opened system Power / Restart menu." }
            DeviceActionType.ACC_POWER_OFF -> runAccessibility {
                powerMenuAndSelect(listOf("Power off", "Shut down", "Turn off")) to
                    "Opened Power menu to shut down phone."
            }
            DeviceActionType.ACC_RESTART -> runAccessibility {
                powerMenuAndSelect(listOf("Restart", "Reboot")) to
                    "Opened Power menu to restart phone."
            }
            DeviceActionType.ACC_SPLIT_SCREEN -> runAccessibility { splitScreenAction() to "Toggled split screen." }
            DeviceActionType.ACC_SCROLL_DOWN -> runAccessibility { scrollScreen(forward = true) to "Scrolled down." }
            DeviceActionType.ACC_SCROLL_UP -> runAccessibility { scrollScreen(forward = false) to "Scrolled up." }
            DeviceActionType.ACC_SWIPE_LEFT -> runAccessibility { swipeDirection("left") to "Swiped left." }
            DeviceActionType.ACC_SWIPE_RIGHT -> runAccessibility { swipeDirection("right") to "Swiped right." }
            DeviceActionType.ACC_TAP_TEXT -> runAccessibility {
                val target = proposal.parameter.orEmpty()
                tapByText(target) to "Tapped \"$target\"."
            }
            DeviceActionType.ACC_LONG_PRESS_TEXT -> runAccessibility {
                val target = proposal.parameter.orEmpty()
                longPressByText(target) to "Long pressed \"$target\"."
            }
            DeviceActionType.ACC_TYPE_TEXT -> runAccessibility {
                val text = proposal.parameter.orEmpty()
                typeIntoFocusedField(text) to "Typed text into active field."
            }
            DeviceActionType.ACC_READ_SCREEN -> {
                val service = UltronAccessibilityService.instance
                    ?: return ActionExecutionResult(false, "Enable App Control in Accessibility Settings first.")
                ActionExecutionResult(true, service.readScreenSummary())
            }
            DeviceActionType.SET_THEME_MODERN -> ActionExecutionResult(true, "Switched theme to Modern Cyan.")
            DeviceActionType.SET_THEME_IRON_MAN -> ActionExecutionResult(true, "Switched theme to Iron Man.")
            DeviceActionType.SET_THEME_ULTRON -> ActionExecutionResult(true, "Switched theme to Ultron Core.")
            DeviceActionType.SET_COLOR -> ActionExecutionResult(true, "Updated accent color.")
            DeviceActionType.SET_CENTREPIECE_ORB -> ActionExecutionResult(true, "Switched centrepiece to 3D Particle Orb.")
            DeviceActionType.SET_CENTREPIECE_REACTOR -> ActionExecutionResult(true, "Switched centrepiece to Arc Reactor.")
            DeviceActionType.SAVE_MEMORY -> ActionExecutionResult(true, "Saved to Memory.")
            DeviceActionType.SWITCH_MOOD_FOCUS -> ActionExecutionResult(true, "Switched workspace to Tactical Focus.")
            DeviceActionType.SWITCH_MOOD_CODE -> ActionExecutionResult(true, "Switched workspace to Neural Dev.")
            DeviceActionType.SWITCH_MOOD_SENTRY -> ActionExecutionResult(true, "Switched workspace to Sentry Watch.")
            DeviceActionType.SWITCH_MOOD_RELAX -> ActionExecutionResult(true, "Switched workspace to Ambient Calm.")
            DeviceActionType.RUN_DIAGNOSTIC -> ActionExecutionResult(true, "Telemetry scan refreshed.")
        }
    }

    private fun runAccessibility(block: UltronAccessibilityService.() -> Pair<Boolean, String>): ActionExecutionResult {
        val service = UltronAccessibilityService.instance
        if (service == null) {
            openAccessibilitySettings()
            return ActionExecutionResult(
                false,
                "App Control is off. Enable Ultron AI in Accessibility Settings."
            )
        }
        val (ok, msg) = service.block()
        return ActionExecutionResult(ok, if (ok) msg else "Could not perform action on current screen.")
    }

    fun openAccessibilitySettings() {
        try {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    fun setTorch(enabled: Boolean): ActionExecutionResult {
        val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            ?: return ActionExecutionResult(false, "Camera hardware unavailable on this device.")
        return try {
            val backFlashId = cameraManager.cameraIdList.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                    chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
            }
            if (backFlashId == null) {
                ActionExecutionResult(false, "No rear flash hardware detected.")
            } else {
                cameraManager.setTorchMode(backFlashId, enabled)
                ActionExecutionResult(
                    success = true,
                    message = if (enabled) "Flashlight engaged." else "Flashlight disengaged.",
                    torchState = enabled
                )
            }
        } catch (e: Exception) {
            ActionExecutionResult(false, e.localizedMessage ?: "Unable to toggle flashlight.")
        }
    }

    private fun muteMedia(): ActionExecutionResult {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return ActionExecutionResult(false, "Audio service unavailable.")
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, 0, AudioManager.FLAG_SHOW_UI)
        return ActionExecutionResult(true, "Media volume muted (calls & alarms stay active).")
    }

    private fun adjustMediaVolume(direction: Int): ActionExecutionResult {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return ActionExecutionResult(false, "Audio service unavailable.")
        audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI)
        return ActionExecutionResult(
            true,
            if (direction == AudioManager.ADJUST_RAISE) "Media volume raised." else "Media volume lowered."
        )
    }

    private fun setMaxMediaVolume(): ActionExecutionResult {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return ActionExecutionResult(false, "Audio service unavailable.")
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, max, AudioManager.FLAG_SHOW_UI)
        return ActionExecutionResult(true, "Media volume set to maximum.")
    }

    private fun dispatchMediaKey(keyCode: Int, message: String): ActionExecutionResult {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return ActionExecutionResult(false, "Audio service unavailable.")
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        return ActionExecutionResult(true, message)
    }

    private fun setRingerMode(mode: Int, message: String): ActionExecutionResult {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return ActionExecutionResult(false, "Audio service unavailable.")
        return try {
            audio.ringerMode = mode
            ActionExecutionResult(true, message)
        } catch (_: SecurityException) {
            launchSettings(Settings.ACTION_SOUND_SETTINGS, "Sound settings (Do Not Disturb access required)")
        }
    }

    @Suppress("DEPRECATION")
    fun wakeScreen(): ActionExecutionResult {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            ?: return ActionExecutionResult(false, "Power service unavailable.")
        return try {
            val wakeLock = pm.newWakeLock(
                PowerManager.FULL_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
                "ultron:WakeScreenLock"
            )
            wakeLock.acquire(5_000L)
            ActionExecutionResult(true, "Screen turned on and awake.")
        } catch (e: Exception) {
            ActionExecutionResult(false, e.localizedMessage ?: "Unable to wake screen.")
        }
    }

    private fun setBrightness(percent: Int, auto: Boolean): ActionExecutionResult {
        if (!Settings.System.canWrite(context)) {
            try {
                val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                    data = Uri.parse("package:${context.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (_: Exception) {
            }
            return ActionExecutionResult(
                false,
                "Grant 'Modify system settings' permission to adjust screen brightness."
            )
        }
        return try {
            val resolver = context.contentResolver
            if (auto) {
                Settings.System.putInt(
                    resolver,
                    Settings.System.SCREEN_BRIGHTNESS_MODE,
                    Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
                )
                ActionExecutionResult(true, "Enabled automatic brightness.")
            } else {
                Settings.System.putInt(
                    resolver,
                    Settings.System.SCREEN_BRIGHTNESS_MODE,
                    Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
                )
                val value = (percent.coerceIn(5, 100) * 255) / 100
                Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS, value)
                ActionExecutionResult(true, "Brightness set to $percent%.")
            }
        } catch (e: Exception) {
            ActionExecutionResult(false, e.localizedMessage ?: "Failed to adjust brightness.")
        }
    }

    private fun launchCamera(isVideo: Boolean): ActionExecutionResult {
        val primaryAction = if (isVideo) {
            MediaStore.INTENT_ACTION_VIDEO_CAMERA
        } else {
            MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA
        }
        return try {
            val intent = Intent(primaryAction).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            ActionExecutionResult(true, if (isVideo) "Launched Video Camera." else "Launched Camera.")
        } catch (_: ActivityNotFoundException) {
            try {
                val fallback = Intent(
                    if (isVideo) MediaStore.ACTION_VIDEO_CAPTURE else MediaStore.ACTION_IMAGE_CAPTURE
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(fallback)
                ActionExecutionResult(true, "Launched Camera.")
            } catch (_: Exception) {
                ActionExecutionResult(false, "No camera application available on this device.")
            }
        } catch (e: Exception) {
            ActionExecutionResult(false, e.localizedMessage ?: "Failed to open camera.")
        }
    }

    private fun launchCategoryApp(category: String, label: String): ActionExecutionResult {
        return try {
            val intent = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, category)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            ActionExecutionResult(true, "Opened $label.")
        } catch (_: ActivityNotFoundException) {
            ActionExecutionResult(false, "No $label app found on this device.")
        } catch (e: Exception) {
            ActionExecutionResult(false, e.localizedMessage ?: "Failed to open $label.")
        }
    }

    private fun launchSettingsPanel(
        panelAction: String,
        fallbackAction: String,
        label: String
    ): ActionExecutionResult {
        return try {
            val intent = Intent(panelAction).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            ActionExecutionResult(true, "Opened $label.")
        } catch (_: ActivityNotFoundException) {
            launchSettings(fallbackAction, label)
        } catch (e: Exception) {
            ActionExecutionResult(false, e.localizedMessage ?: "Failed to open $label.")
        }
    }

    private fun launchSettings(action: String, label: String): ActionExecutionResult {
        return try {
            val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            ActionExecutionResult(true, "Opened $label.")
        } catch (_: Exception) {
            ActionExecutionResult(false, "Unable to open $label on this device.")
        }
    }

    private fun launchTimer(parameter: String?): ActionExecutionResult {
        val seconds = parameter?.toIntOrNull()?.coerceIn(5, 86_400) ?: 300
        return try {
            val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
                putExtra(AlarmClock.EXTRA_LENGTH, seconds)
                putExtra(AlarmClock.EXTRA_MESSAGE, "Ultron Focus Timer")
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ActionExecutionResult(true, "Prepared ${seconds}s countdown timer.")
        } catch (_: ActivityNotFoundException) {
            ActionExecutionResult(false, "No Clock app available to launch timer.")
        }
    }

    private fun launchAlarm(parameter: String?): ActionExecutionResult {
        val parts = parameter?.split(":")?.mapNotNull { it.trim().toIntOrNull() }
        val hour = parts?.getOrNull(0)?.coerceIn(0, 23) ?: 7
        val minute = parts?.getOrNull(1)?.coerceIn(0, 59) ?: 0
        return try {
            val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, hour)
                putExtra(AlarmClock.EXTRA_MINUTES, minute)
                putExtra(AlarmClock.EXTRA_MESSAGE, "Ultron Scheduled Directive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ActionExecutionResult(true, "Opened alarm setup for %02d:%02d.".format(hour, minute))
        } catch (_: ActivityNotFoundException) {
            ActionExecutionResult(false, "No Clock app available to set alarm.")
        }
    }

    private fun launchDialer(parameter: String?): ActionExecutionResult {
        val sanitized = parameter?.replace(Regex("[^0-9+*#]"), "").orEmpty()
        return try {
            val uri = if (sanitized.isNotBlank()) Uri.parse("tel:$sanitized") else Uri.parse("tel:")
            val intent = Intent(Intent.ACTION_DIAL, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            ActionExecutionResult(
                true,
                if (sanitized.isNotBlank()) "Opened dialer with $sanitized." else "Opened Phone dialer."
            )
        } catch (_: ActivityNotFoundException) {
            ActionExecutionResult(false, "No Phone dialer app available.")
        }
    }

    private fun launchUrl(parameter: String?): ActionExecutionResult {
        val raw = parameter?.trim().orEmpty()
        val normalized = when {
            raw.startsWith("https://", ignoreCase = true) || raw.startsWith("http://", ignoreCase = true) -> raw
            raw.isNotBlank() -> "https://$raw"
            else -> "https://www.google.com"
        }
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            ActionExecutionResult(true, "Opened $normalized.")
        } catch (_: ActivityNotFoundException) {
            ActionExecutionResult(false, "No browser available to open link.")
        }
    }

    private fun launchWebSearch(query: String?): ActionExecutionResult {
        val safeQuery = query?.trim().orEmpty().ifBlank { "Android system optimization" }
        return try {
            val uri = Uri.parse("https://www.google.com/search?q=${Uri.encode(safeQuery)}")
            val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            ActionExecutionResult(true, "Launched web recon for \"$safeQuery\".")
        } catch (_: ActivityNotFoundException) {
            ActionExecutionResult(false, "No browser available to open web search.")
        }
    }

    private fun launchSms(parameter: String?): ActionExecutionResult {
        val raw = parameter?.trim().orEmpty()
        val parts = raw.split("|", limit = 2)
        val number = parts.getOrNull(0)?.trim().orEmpty()
        val body = parts.getOrNull(1)?.trim().orEmpty()
        return try {
            val uri = Uri.parse("smsto:${Uri.encode(number)}")
            val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
                if (body.isNotBlank()) putExtra("sms_body", body)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ActionExecutionResult(true, "Prepared SMS composer${if (number.isNotBlank()) " for $number" else ""}.")
        } catch (_: ActivityNotFoundException) {
            ActionExecutionResult(false, "No SMS messaging app available.")
        }
    }

    private fun launchNavigation(destination: String?): ActionExecutionResult {
        val place = destination?.trim().orEmpty().ifBlank { "nearest gas station" }
        return try {
            val uri = Uri.parse("geo:0,0?q=${Uri.encode(place)}")
            val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            ActionExecutionResult(true, "Opened Maps navigation for \"$place\".")
        } catch (_: ActivityNotFoundException) {
            launchWebSearch("directions to $place")
        }
    }

    private fun launchMediaSearch(query: String?): ActionExecutionResult {
        val q = query?.trim().orEmpty().ifBlank { "lofi beats" }
        return try {
            val intent = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).apply {
                putExtra(MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/*")
                putExtra(android.app.SearchManager.QUERY, q)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ActionExecutionResult(true, "Playing \"$q\".")
        } catch (_: ActivityNotFoundException) {
            launchUrl("https://www.youtube.com/results?search_query=${Uri.encode(q)}")
        }
    }

    private fun launchNamedApp(appQuery: String?): ActionExecutionResult {
        val query = appQuery?.trim().orEmpty()
        if (query.isBlank()) return ActionExecutionResult(false, "No app name specified.")
        val lower = query.lowercase()

        val knownPackages = mapOf(
            "whatsapp" to "com.whatsapp",
            "youtube" to "com.google.android.youtube",
            "instagram" to "com.instagram.android",
            "chrome" to "com.android.chrome",
            "maps" to "com.google.android.apps.maps",
            "google maps" to "com.google.android.apps.maps",
            "gmail" to "com.google.android.gm",
            "spotify" to "com.spotify.music",
            "telegram" to "org.telegram.messenger",
            "play store" to "com.android.vending",
            "photos" to "com.google.android.apps.photos",
            "google photos" to "com.google.android.apps.photos",
            "drive" to "com.google.android.apps.docs",
            "gpay" to "com.google.android.apps.nbu.paisa.user",
            "google pay" to "com.google.android.apps.nbu.paisa.user"
        )

        val matchedPkg = knownPackages.entries.firstOrNull { (k, _) -> lower.contains(k) }?.value
        if (matchedPkg != null) {
            val launch = context.packageManager.getLaunchIntentForPackage(matchedPkg)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launch)
                return ActionExecutionResult(true, "Opened $query.")
            }
        }

        val categoryMatch = when {
            "music" in lower -> Intent.CATEGORY_APP_MUSIC
            "mail" in lower || "email" in lower -> Intent.CATEGORY_APP_EMAIL
            "map" in lower -> Intent.CATEGORY_APP_MAPS
            "store" in lower || "market" in lower -> Intent.CATEGORY_APP_MARKET
            "browser" in lower -> Intent.CATEGORY_APP_BROWSER
            "calc" in lower -> Intent.CATEGORY_APP_CALCULATOR
            "calendar" in lower -> Intent.CATEGORY_APP_CALENDAR
            "gallery" in lower -> Intent.CATEGORY_APP_GALLERY
            "message" in lower || "sms" in lower -> Intent.CATEGORY_APP_MESSAGING
            "contact" in lower -> Intent.CATEGORY_APP_CONTACTS
            else -> null
        }
        if (categoryMatch != null) {
            val res = launchCategoryApp(categoryMatch, query)
            if (res.success) return res
        }

        // Check declared launcher activities matching label
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(mainIntent, 0)
        }
        val labelMatch = resolved.firstOrNull { info ->
            info.loadLabel(pm).toString().contains(query, ignoreCase = true)
        }
        if (labelMatch != null) {
            val pkg = labelMatch.activityInfo.packageName
            val launch = pm.getLaunchIntentForPackage(pkg)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launch)
                return ActionExecutionResult(true, "Opened ${labelMatch.loadLabel(pm)}.")
            }
        }

        // Accessibility fallback: return Home & tap app icon by text if visible
        val acc = UltronAccessibilityService.instance
        if (acc != null) {
            if (acc.tapByText(query)) {
                return ActionExecutionResult(true, "Tapped $query on screen.")
            }
        }

        if ("youtube" in lower) {
            return launchUrl("https://www.youtube.com")
        }
        return ActionExecutionResult(false, "Could not find app \"$query\". Say \"go home\" or enable App Control to tap it.")
    }
}
