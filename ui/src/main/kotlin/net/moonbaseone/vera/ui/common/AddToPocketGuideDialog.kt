package net.moonbaseone.vera.ui.common

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import net.moonbaseone.vera.shared.appointments.AppointmentSummary
import net.moonbaseone.vera.shared.appointments.toSummary
import net.moonbaseone.vera.shared.careplan.CarePlanRepository
import net.moonbaseone.vera.shared.pocket.PocketGuideStore
import net.moonbaseone.vera.shared.pocket.actionItemId
import net.moonbaseone.vera.shared.ui.DesignTokens
import net.moonbaseone.vera.shared.ui.UiCopy
import net.moonbaseone.vera.ui.appointments.formatAppointmentWhen
import net.moonbaseone.vera.ui.theme.lavenderWash
import org.koin.compose.koinInject

@Composable
fun AddToPocketGuideButton(
    actionSource: String,
    actionText: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val pocketStore = koinInject<PocketGuideStore>()
    val carePlanRepository = koinInject<CarePlanRepository>()
    var showPicker by remember { mutableStateOf(false) }
    var appointments by remember { mutableStateOf<List<AppointmentSummary>>(emptyList()) }
    val actionId = remember(actionSource, actionText) { actionItemId(actionSource, actionText) }
    val guides by pocketStore.guides.collectAsState()

    val linkedIds = guides.values
        .filter { actionId in it.linkedActionItemIds }
        .map { it.appointmentId }
        .toSet()
    val linked = appointments.filter { it.id in linkedIds }

    LaunchedEffect(Unit) {
        appointments = carePlanRepository.fetchAppointments()
            .map { it.toSummary() }
            .sortedBy { it.startIso }
    }

    CompactLinkCard(
        title = UiCopy.BLUEPRINT_ACTION_POINTS,
        body = actionText,
        link = linkedCaption(linked, appointments.size),
        icon = Icons.Outlined.CheckCircle,
        onClick = { showPicker = true },
        modifier = modifier,
    )

    if (showPicker) {
        AppointmentQuestionsSheet(
            actionText = actionText,
            appointments = appointments,
            initiallySelected = linkedIds,
            onDismiss = { showPicker = false },
            onSave = { selected ->
                val added = appointments.filter { it.id in selected && it.id !in linkedIds }
                val removed = appointments.filter { it.id !in selected && it.id in linkedIds }
                added.forEach { pocketStore.linkActionItem(it.id, actionId, actionText) }
                removed.forEach { pocketStore.unlinkActionItem(it.id, actionId) }
                showPicker = false
                val message = confirmationMessage(
                    added = added,
                    removed = removed,
                    coversAll = selected.size == appointments.size && appointments.isNotEmpty(),
                )
                if (message != null) {
                    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppointmentQuestionsSheet(
    actionText: String,
    appointments: List<AppointmentSummary>,
    initiallySelected: Set<String>,
    onDismiss: () -> Unit,
    onSave: (Set<String>) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selected by remember(initiallySelected) { mutableStateOf(initiallySelected) }
    val allSelected = appointments.isNotEmpty() && selected.size == appointments.size
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
        ) {
            Text(
                UiCopy.PICK_APPOINTMENT_FOR_GUIDE,
                style = MaterialTheme.typography.titleLarge,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(actionText, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(16.dp))
            if (appointments.isNotEmpty()) {
                AllAppointmentsRow(
                    checked = allSelected,
                    onToggle = {
                        selected = if (allSelected) emptySet() else appointments.map { it.id }.toSet()
                    },
                )
                Spacer(modifier = Modifier.height(10.dp))
            }
            LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                items(appointments, key = { it.id }) { appt ->
                    AppointmentPickCard(
                        appointment = appt,
                        checked = appt.id in selected,
                        onToggle = {
                            selected = if (appt.id in selected) selected - appt.id else selected + appt.id
                        },
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = { onSave(selected) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Text(UiCopy.PICK_APPOINTMENT_SAVE)
            }
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(UiCopy.PICK_APPOINTMENT_CANCEL)
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun AllAppointmentsRow(
    checked: Boolean,
    onToggle: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(DesignTokens.CARD_RADIUS_DP.dp),
        color = MaterialTheme.colorScheme.surface,
        border = if (checked) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .clickable(onClick = onToggle)
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = checked, onCheckedChange = { onToggle() })
            Text(
                UiCopy.PICK_APPOINTMENT_ALL,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun AppointmentPickCard(
    appointment: AppointmentSummary,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(DesignTokens.CARD_RADIUS_DP.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp,
        border = if (checked) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp),
    ) {
        Row(
            modifier = Modifier
                .clickable(onClick = onToggle)
                .padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = checked, onCheckedChange = { onToggle() })
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    formatAppointmentWhen(appointment.startIso),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    appointment.serviceType,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            SoftIconCircle(
                icon = Icons.Outlined.CalendarMonth,
                size = 36.dp,
                wash = lavenderWash(),
                tint = MaterialTheme.colorScheme.secondary,
            )
        }
    }
}

private fun linkedCaption(linked: List<AppointmentSummary>, total: Int): String = when {
    linked.isEmpty() -> UiCopy.ADD_TO_POCKET_GUIDE
    total > 0 && linked.size == total -> UiCopy.ADDED_TO_QUESTIONS_ALL
    linked.size == 1 -> UiCopy.addedToQuestions(linked.first().serviceType)
    else -> UiCopy.addedToQuestionsCount(linked.size)
}

private fun confirmationMessage(
    added: List<AppointmentSummary>,
    removed: List<AppointmentSummary>,
    coversAll: Boolean,
): String? = when {
    added.isEmpty() && removed.isEmpty() -> null
    added.isNotEmpty() && coversAll -> UiCopy.ADDED_TO_QUESTIONS_ALL
    added.size == 1 && removed.isEmpty() -> UiCopy.addedToQuestions(added.first().serviceType)
    added.isNotEmpty() -> UiCopy.addedToQuestionsCount(added.size)
    removed.size == 1 -> UiCopy.removedFromQuestions(removed.first().serviceType)
    else -> UiCopy.removedFromQuestionsCount(removed.size)
}
