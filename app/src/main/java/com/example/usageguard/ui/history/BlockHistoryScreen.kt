package com.example.usageguard.ui.history

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Block
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.usageguard.ui.design.UgRadius
import androidx.compose.ui.unit.sp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.usageguard.R
import com.example.usageguard.data.BlockEvent
import com.example.usageguard.data.BlockListDataStore
import com.example.usageguard.data.BlockReason
import com.example.usageguard.ui.theme.AppColors
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.ui.text.style.TextOverflow

class BlockHistoryViewModel(application: Application) : AndroidViewModel(application) {

    private val store = BlockListDataStore(application.applicationContext)

    val events = store.blockEvents.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    fun clear() {
        viewModelScope.launch { store.clearHistory() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlockHistoryScreen(
    onBack: () -> Unit,
    viewModel: BlockHistoryViewModel = viewModel(),
    previewEvents: List<BlockEvent>? = null
) {
    val vmEvents by viewModel.events.collectAsState()
    val events = previewEvents ?: vmEvents
    val context = LocalContext.current

    Scaffold(
        containerColor = AppColors.Background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.history_title),
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Text(
                            text = stringResource(R.string.history_subtitle),
                            fontSize = 11.sp,
                            color = AppColors.TextGray
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "رجوع",
                            tint = AppColors.TextWhite
                        )
                    }
                },
                actions = {
                    if (events.isNotEmpty()) {
                        TextButton(onClick = { viewModel.clear() }) {
                            Text(
                                text = stringResource(R.string.history_clear),
                                color = AppColors.Red,
                                fontSize = 12.sp
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = AppColors.Background,
                    titleContentColor = AppColors.TextWhite
                )
            )
        }
    ) { padding ->
        if (events.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.history_empty),
                    color = AppColors.TextGray,
                    fontSize = 14.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(events) { event ->
                    BlockEventRow(event = event, appLabel = resolveLabel(context, event.packageName))
                }
            }
        }
    }
}

@Composable
private fun BlockEventRow(event: BlockEvent, appLabel: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
        shape = RoundedCornerShape(UgRadius.card)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Block,
                contentDescription = null,
                tint = AppColors.Red
            )

            Spacer(modifier = Modifier.padding(horizontal = 6.dp))

            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = appLabel,
                    color = AppColors.TextWhite,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${formatTime(event.timestamp)} · ${reasonLabel(event.reason)}",
                    color = AppColors.TextGray,
                    fontSize = 11.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun reasonLabel(reason: BlockReason): String = when (reason) {
    BlockReason.MANUAL -> stringResource(R.string.history_reason_manual)
    BlockReason.LIMIT -> stringResource(R.string.history_reason_limit)
    BlockReason.SCHEDULE -> stringResource(R.string.history_reason_schedule)
}

private fun formatTime(timestamp: Long): String =
    SimpleDateFormat("d MMM · HH:mm", Locale.forLanguageTag("ar-EG-u-nu-latn")).format(Date(timestamp))

private fun resolveLabel(context: android.content.Context, packageName: String): String {
    return try {
        val pm = context.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
    } catch (e: Exception) {
        // لو التطبيق اتشال من الجهاز: اسم مقروء بدل الباكدج
        packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }
    }
}
