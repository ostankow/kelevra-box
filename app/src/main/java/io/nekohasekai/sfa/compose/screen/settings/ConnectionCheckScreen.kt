package io.nekohasekai.sfa.compose.screen.settings

import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import io.nekohasekai.sfa.Kelevra
import io.nekohasekai.sfa.bg.AutoMode
import io.nekohasekai.sfa.bg.DefaultNetworkMonitor
import io.nekohasekai.sfa.bg.path.HonestProbe
import io.nekohasekai.sfa.compose.screen.home.ChannelRow
import io.nekohasekai.sfa.compose.theme.K
import io.nekohasekai.sfa.compose.theme.KButton
import io.nekohasekai.sfa.compose.theme.KCard
import io.nekohasekai.sfa.compose.theme.KDim
import io.nekohasekai.sfa.compose.theme.KDivider
import io.nekohasekai.sfa.compose.theme.KRowItem
import io.nekohasekai.sfa.compose.theme.KScreenHeader
import io.nekohasekai.sfa.constant.Status
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.UnknownHostException

private enum class CheckResult { Passed, Failed, Skipped }

private data class CheckLine(val title: String, val detail: String, val result: CheckResult)

@Composable
fun ConnectionCheckScreen(
    status: Status,
    outbound: String?,
    channels: List<ChannelRow>,
    onSelectChannel: (String) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val manager = remember(context) { ContextCompat.getSystemService(context, ConnectivityManager::class.java) }
    var attempt by remember { mutableIntStateOf(0) }
    var checking by remember { mutableStateOf(true) }
    var lines by remember { mutableStateOf(emptyList<CheckLine>()) }
    var pendingSwitch by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(attempt, status, outbound) {
        pendingSwitch = null
        checking = true
        lines = emptyList()
        try {
            val current = manager?.activeNetwork
            val physical = DefaultNetworkMonitor.defaultNetwork ?: current?.takeIf {
                manager?.getNetworkCapabilities(it)?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == false
            }
            lines = listOf(
                CheckLine("Wi‑Fi или мобильная сеть",
                    if (physical != null) "Телефон подключён к сети" else "Телефон не видит подключение к сети",
                    if (physical != null) CheckResult.Passed else CheckResult.Failed),
            )

            val dns = withContext(Dispatchers.IO) {
                val lookupNetwork = current ?: physical
                if (lookupNetwork == null) {
                    CheckLine("DNS", "Сеть недоступна", CheckResult.Skipped)
                } else {
                    try {
                        lookupNetwork.getAllByName(Kelevra.SUBSCRIPTION_HOST)
                        CheckLine("DNS", "Имя сервера разрешается", CheckResult.Passed)
                    } catch (_: UnknownHostException) {
                        CheckLine("DNS", "Не удалось получить адрес сервера", CheckResult.Failed)
                    }
                }
            }
            lines = lines + dns

            val entry = AutoMode.diagnosticEntry(outbound)
            val tunnel = when {
                status != Status.Started ->
                    CheckLine("Трафик через VPN", "Включите VPN для проверки", CheckResult.Skipped)
                physical == null ->
                    CheckLine("Трафик через VPN", "Сначала восстановите Wi‑Fi или мобильную сеть", CheckResult.Skipped)
                entry == null ->
                    CheckLine("Трафик через VPN", "Для выбранного выхода проверка недоступна", CheckResult.Skipped)
                else -> {
                    val probe = withContext(Dispatchers.IO) {
                        HonestProbe.measure(entry, "проверка подключения")
                    }
                    val result = when (probe.verdict) {
                        HonestProbe.Verdict.Live -> CheckResult.Passed
                        HonestProbe.Verdict.Dead -> CheckResult.Failed
                        HonestProbe.Verdict.Unmeasurable -> CheckResult.Skipped
                    }
                    val detail = when {
                        probe.live -> "Получен ответ через VPN · ${probe.latencyMs} мс"
                        probe.reason == HonestProbe.ENTRY_REFUSED -> "Локальный вход VPN не отвечает"
                        probe.reason.startsWith("путь не открыл соединение") ->
                            "Выбранный выход не открыл соединение"
                        probe.measured -> "Через выбранный выход не получен ответ"
                        else -> "Не удалось проверить этот выход"
                    }
                    CheckLine("Трафик через VPN", detail, result)
                }
            }
            lines = lines + tunnel
        } finally {
            checking = false
        }
    }

    val reserve = channels.filter {
        !it.selected && it.name != outbound && it.delayMs > 0 && AutoMode.diagnosticEntry(it.name) != null
    }.minByOrNull { it.delayMs }

    Column(
        Modifier.fillMaxSize().background(K.Bg).verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
    ) {
        KScreenHeader(title = "Проверка подключения", subtitle = outbound, onBack = onBack)
        KCard(modifier = Modifier.padding(horizontal = KDim.Pad, vertical = 8.dp)) {
            Column {
                lines.forEachIndexed { index, line ->
                    if (index > 0) KDivider()
                    KRowItem(title = line.title, subtitle = line.detail, trailing = {
                        Text(
                            text = when (line.result) {
                                CheckResult.Passed -> "✓"
                                CheckResult.Failed -> "✕"
                                CheckResult.Skipped -> "—"
                            },
                            color = when (line.result) {
                                CheckResult.Passed -> K.Ok
                                CheckResult.Failed -> K.Err
                                CheckResult.Skipped -> K.Dim2
                            },
                        )
                    })
                }
                if (checking) KRowItem(title = "Проверка…")
            }
        }
        KButton(
            text = "Проверить ещё раз", enabled = !checking, onClick = { attempt++ },
            modifier = Modifier.padding(horizontal = KDim.Pad, vertical = 4.dp),
        )
        if (!checking && status == Status.Started && lines.lastOrNull()?.result == CheckResult.Failed && reserve != null) {
            KButton(
                text = if (pendingSwitch == reserve.name) "Запрошено переключение" else "Выбрать ${reserve.name}",
                ghost = true,
                enabled = pendingSwitch != reserve.name,
                onClick = { pendingSwitch = reserve.name; onSelectChannel(reserve.name) },
                modifier = Modifier.padding(horizontal = KDim.Pad, vertical = 4.dp),
            )
        }
    }
}
