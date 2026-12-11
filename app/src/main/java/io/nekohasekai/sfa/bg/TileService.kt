package io.nekohasekai.sfa.bg

import android.app.KeyguardManager
import android.app.PendingIntent
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.content.Context
import android.os.UserManager
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.annotation.RequiresApi
import io.nekohasekai.sfa.compose.MainActivity
import io.nekohasekai.sfa.constant.ServiceMode
import io.nekohasekai.sfa.constant.Status
import io.nekohasekai.sfa.database.Settings

@RequiresApi(24)
class TileService :
    TileService(),
    ServiceConnection.Callback {
    companion object {
        private const val TAG = "TileService"
    }

    private val connection = ServiceConnection(this, this)
    private var ready = false

    override fun onServiceStatusChanged(status: Status) {
        ready = true
        qsTile?.apply {
            state =
                when (status) {
                    Status.Started -> Tile.STATE_ACTIVE
                    Status.Stopped -> Tile.STATE_INACTIVE
                    else -> Tile.STATE_UNAVAILABLE
                }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                subtitle = when (status) {
                    Status.Started -> "Включён"
                    Status.Stopped -> "Выключен"
                    Status.Starting -> "Подключение…"
                    Status.Stopping -> "Отключение…"
                }
            }
            updateTile()
        }
    }

    /**
     * Разблокировано ли шифрованное хранилище пользователя.
     *
     * Плитка объявлена `directBootAware` (так в апстриме), поэтому система поднимает её
     * ещё ДО первой разблокировки телефона — а до неё CE-хранилища не существует и любое
     * обращение к Room отвечает `SQLiteCantOpenDatabaseException`.
     */
    private fun userUnlocked(): Boolean =
        (getSystemService(Context.USER_SERVICE) as UserManager).isUserUnlocked

    override fun onStartListening() {
        super.onStartListening()
        // connect() читает Settings.serviceClass(), то есть Room. До разблокировки это
        // роняло ВЕСЬ процесс приложения, а система тут же поднимала плитку заново —
        // получался круг падений каждые три с половиной секунды (замерено в эмуляторе
        // 17.08.2026: девять падений за двадцать восемь секунд). Пока хранилища нет,
        // плитку просто показываем недоступной: нажать на неё всё равно нельзя, а
        // разблокировка приведёт сюда снова.
        if (!userUnlocked()) {
            KLog.i(TAG, "телефон ещё не разблокирован — состояние плитки спросим после разблокировки")
            qsTile?.apply {
                state = Tile.STATE_UNAVAILABLE
                updateTile()
            }
            return
        }
        connection.connect()
    }

    override fun onStopListening() {
        ready = false
        connection.disconnect()
        super.onStopListening()
    }

    override fun onClick() {
        val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        if (keyguardManager.isKeyguardLocked) {
            unlockAndRun {
                toggleService()
            }
        } else {
            toggleService()
        }
    }

    private fun toggleService() {
        if (!userUnlocked() || !ready) return
        when (connection.status) {
            Status.Stopped -> {
                if (Settings.selectedProfile == -1L ||
                    (Settings.serviceMode == ServiceMode.VPN && VpnService.prepare(this) != null)
                ) {
                    openAppForStart()
                    return
                }
                try {
                    BoxService.start()
                } catch (e: IllegalStateException) {
                    KLog.w(TAG, "Запуск из плитки: ${e.message}")
                    openAppForStart()
                }
            }
            Status.Started -> BoxService.stop("человек: плитка")
            else -> Unit
        }
    }

    @Suppress("DEPRECATION")
    private fun openAppForStart() {
        val intent = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE))
        } else {
            startActivityAndCollapse(intent)
        }
    }
}
