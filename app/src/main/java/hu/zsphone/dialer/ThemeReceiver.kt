package hu.zsphone.dialer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import hu.zsphone.dialer.data.SettingsStore
import hu.zsphone.dialer.ui.FlowTheme
import hu.zsphone.dialer.ui.ThemeSync

/** A másik Flow app témaváltása: ugyanazt a témát itt is beállítja. */
class ThemeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ThemeSync.ACTION) return
        val theme = FlowTheme.of(intent.getStringExtra(ThemeSync.EXTRA))
        SettingsStore.init(context.applicationContext)
        if (SettingsStore.state.value.flowTheme != theme.name) {
            SettingsStore.update { it.copy(flowTheme = theme.name) }
        }
    }
}
