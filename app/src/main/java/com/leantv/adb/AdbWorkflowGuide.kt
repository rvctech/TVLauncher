package com.leantv.adb

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.leantv.optimiser.SurfaceCard
import com.leantv.ui.components.ScreenScaffold
import com.leantv.ui.theme.LeanTvColors
import com.leantv.ui.theme.LeanTvType

@Composable
fun AdbWorkflowGuide(onBack: () -> Unit, onHome: (() -> Unit)? = null) {
    ScreenScaffold(
        title = "ADB maintenance",
        subtitle = "Computer-assisted workflow",
        onBack = onBack,
        onHome = onHome,
    ) {
        Text(
            text = "ADB runs on a computer, not inside LeanTV. Confirm the target device identity " +
                "before every command, review each change, and keep a change log.",
            style = LeanTvType.Body,
        )
        Spacer(modifier = Modifier.height(16.dp))

        SurfaceCard(title = "1 · Connect and identify") {
            Text(text = "Enable Developer Options and ADB debugging on the TV, then authorise the computer.", style = LeanTvType.Body)
            Spacer(modifier = Modifier.height(10.dp))
            Command("adb devices")
            Command("adb shell getprop ro.product.model")
            Command("adb shell getprop ro.build.version.release")
            Command("adb shell getprop ro.build.fingerprint")
        }

        Spacer(modifier = Modifier.height(14.dp))

        SurfaceCard(title = "2 · Export the package inventory") {
            Command("adb shell pm list packages -3  > user-packages.txt")
            Command("adb shell pm list packages -s  > system-packages.txt")
            Text(
                text = "Save these files securely. Package lists can contain device-specific information.",
                style = LeanTvType.Caption,
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        SurfaceCard(title = "3 · Review, confirm, record") {
            Text(
                text = "Identify each package, its purpose and dependencies before changing it. " +
                    "Require confirmation for every change or clearly itemised batch. " +
                    "Record the exact command and result in a change log.",
                style = LeanTvType.Body,
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        SurfaceCard(title = "4 · Restore if needed") {
            Command("adb shell pm enable <PACKAGE>")
            Text(
                text = "Reboot and test Wi-Fi, Bluetooth, HDMI/CEC, audio, updates and remote-control " +
                    "services after any change.",
                style = LeanTvType.Body,
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Do not run bulk pm disable-user, pm uninstall, or process-killing commands as an " +
                "initial optimisation step. Never label an app safe to remove from its name alone.",
            style = LeanTvType.Caption,
        )
    }
}

@Composable
private fun Command(text: String) {
    Text(
        text = text,
        style = LeanTvType.Caption.copy(fontFamily = FontFamily.Monospace),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .border(1.dp, LeanTvColors.Border, RoundedCornerShape(8.dp))
            .background(LeanTvColors.SurfaceRaised, RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
    )
}
