package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CustomerEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.ui.CustomerDetailUiState
import com.example.ui.theme.DueRed
import com.example.ui.theme.DueRedContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.PaidGreen
import com.example.ui.theme.PaidGreenContainer
import com.example.ui.theme.WhatsAppGreen
import com.example.util.BanglaFormatter
import kotlinx.coroutines.launch
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerDetailScreen(
    uiState: CustomerDetailUiState,
    onBack: () -> Unit,
    onAddTransaction: (type: TransactionType, amount: Double, dateMillis: Long, note: String) -> Unit,
    onDeleteTransaction: (Long) -> Unit,
    onUpdateCustomer: (CustomerEntity) -> Unit,
    onDeleteCustomer: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var pendingTransactionType by rememberSaveable { mutableStateOf<TransactionType?>(null) }
    var showEditCustomerDialog by rememberSaveable { mutableStateOf(false) }
    var showDeleteCustomerDialog by rememberSaveable { mutableStateOf(false) }
    var transactionToDelete by remember { mutableStateOf<TransactionEntity?>(null) }

    val customer = uiState.customer

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("detail_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "ফিরে যান"
                        )
                    }
                },
                title = {
                    Text(
                        text = customer?.name ?: "গ্রাহকের হিসাব",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                actions = {
                    if (customer != null && customer.phone.isNotBlank()) {
                        IconButton(
                            onClick = { dialPhone(context, customer.phone) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Call,
                                contentDescription = "কল করুন",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (customer != null) {
                        IconButton(
                            onClick = { showEditCustomerDialog = true },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "তথ্য পরিবর্তন",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            if (customer == null && !uiState.isLoading) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "গ্রাহকের তথ্য পাওয়া যায়নি",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onBack,
                        modifier = Modifier.heightIn(min = 52.dp)
                    ) {
                        Text("হোম স্ক্রিনে ফিরুন")
                    }
                }
            } else if (customer != null) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(key = "due_summary_card") {
                        CustomerDueSummaryCard(
                            customer = customer,
                            currentDue = uiState.currentDue,
                            totalCredit = uiState.totalCredit,
                            totalPayment = uiState.totalPayment
                        )
                    }

                    item(key = "action_buttons") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Button(
                                    onClick = { pendingTransactionType = TransactionType.CREDIT },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 60.dp)
                                        .testTag("credit_button"),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = DueRed,
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AddCircleOutline,
                                        contentDescription = null,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "বাকি দিলাম",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Button(
                                    onClick = { pendingTransactionType = TransactionType.PAYMENT },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 60.dp)
                                        .testTag("payment_button"),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EmeraldPrimary,
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircleOutline,
                                        contentDescription = null,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "টাকা পেলাম",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    if (customer.phone.isBlank()) {
                                        scope.launch {
                                            snackbarHostState.showSnackbar("গ্রাহকের মোবাইল নম্বর যোগ করা নেই। উপরে কলম আইকনে চাপ দিয়ে নম্বর যোগ করুন।")
                                        }
                                    } else {
                                        val launched = openWhatsAppReminder(
                                            context = context,
                                            customerName = customer.name,
                                            phone = customer.phone,
                                            dueAmount = uiState.currentDue
                                        )
                                        if (!launched) {
                                            scope.launch {
                                                snackbarHostState.showSnackbar("হোয়াটসঅ্যাপ খোলা যায়নি। ফোনে হোয়াটসঅ্যাপ ইনস্টল করা আছে কিনা দেখুন।")
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 58.dp)
                                    .testTag("whatsapp_reminder_button"),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = WhatsAppGreen,
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Chat,
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "হোয়াটসঅ্যাপে মনে করিয়ে দিন",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    item(key = "history_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "লেনদেনের ইতিহাস",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "${BanglaFormatter.toBanglaDigits(uiState.transactions.size.toString())} টি",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    if (uiState.transactions.isEmpty()) {
                        item(key = "empty_history") {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ReceiptLong,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(40.dp)
                                    )
                                    Text(
                                        text = "এখনও কোনো লেনদেন হয়নি",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "উপরের \"বাকি দিলাম\" বা \"টাকা পেলাম\" বোতামে চাপ দিয়ে হিসাব যোগ করুন।",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else {
                        items(
                            items = uiState.transactions,
                            key = { it.id }
                        ) { tx ->
                            TransactionHistoryCard(
                                transaction = tx,
                                onClick = { transactionToDelete = tx }
                            )
                        }
                    }
                }
            }
        }
    }

    val activeType = pendingTransactionType
    if (activeType != null) {
        AddTransactionDialog(
            type = activeType,
            onDismiss = { pendingTransactionType = null },
            onSave = { amount, dateMillis, note ->
                onAddTransaction(activeType, amount, dateMillis, note)
                pendingTransactionType = null
            }
        )
    }

    if (showEditCustomerDialog && customer != null) {
        AddCustomerDialog(
            initialName = customer.name,
            initialPhone = customer.phone,
            isEdit = true,
            onDismiss = { showEditCustomerDialog = false },
            onDeleteClick = {
                showEditCustomerDialog = false
                showDeleteCustomerDialog = true
            },
            onSave = { name, phone, _ ->
                onUpdateCustomer(customer.copy(name = name, phone = phone))
                showEditCustomerDialog = false
            }
        )
    }

    if (showDeleteCustomerDialog && customer != null) {
        AlertDialog(
            onDismissRequest = { showDeleteCustomerDialog = false },
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = "গ্রাহক মুছে ফেলবেন?",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "${customer.name}-এর সব তথ্য ও লেনদেনের ইতিহাস স্থায়ীভাবে মুছে যাবে।",
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteCustomerDialog = false
                        onDeleteCustomer()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DueRed),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("হ্যাঁ, মুছে ফেলুন")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showDeleteCustomerDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("না")
                }
            }
        )
    }

    val selectedTx = transactionToDelete
    if (selectedTx != null) {
        AlertDialog(
            onDismissRequest = { transactionToDelete = null },
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = selectedTx.type.labelBangla,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (selectedTx.type == TransactionType.CREDIT) DueRed else PaidGreen
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "পরিমাণ: ${BanglaFormatter.formatTaka(selectedTx.amount)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "তারিখ: ${BanglaFormatter.formatDateBangla(selectedTx.dateMillis)}",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    if (selectedTx.note.isNotBlank()) {
                        Text(
                            text = "বিবরণ: ${selectedTx.note}",
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            },
            confirmButton = {
                OutlinedButton(
                    onClick = { transactionToDelete = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("ঠিক আছে")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        onDeleteTransaction(selectedTx.id)
                        transactionToDelete = null
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("লেনদেন মুছুন", color = DueRed)
                }
            }
        )
    }
}

@Composable
private fun CustomerDueSummaryCard(
    customer: CustomerEntity,
    currentDue: Double,
    totalCredit: Double,
    totalPayment: Double
) {
    val hasDue = currentDue > 0.0
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, if (hasDue) DueRed.copy(alpha = 0.25f) else EmeraldPrimary.copy(alpha = 0.3f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = if (hasDue) DueRedContainer else PaidGreenContainer
            ) {
                Text(
                    text = when {
                        currentDue > 0.0 -> "বর্তমান মোট বাকি"
                        currentDue < 0.0 -> "অগ্রিম জমা আছে"
                        else -> "সব বাকি পরিশোধিত"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (hasDue) DueRed else PaidGreen,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = BanglaFormatter.formatTaka(abs(currentDue)),
                style = MaterialTheme.typography.displaySmall.copy(fontSize = 36.sp),
                fontWeight = FontWeight.Bold,
                color = if (hasDue) DueRed else PaidGreen,
                modifier = Modifier.testTag("customer_current_due_text")
            )

            if (customer.phone.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "মোবাইল: ${BanglaFormatter.formatPhoneForDisplay(customer.phone)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "মোট বাকি দেওয়া",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = BanglaFormatter.formatTaka(totalCredit),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = DueRed
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "মোট টাকা আদায়",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = BanglaFormatter.formatTaka(totalPayment),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = PaidGreen
                    )
                }
            }
        }
    }
}

@Composable
private fun TransactionHistoryCard(
    transaction: TransactionEntity,
    onClick: () -> Unit
) {
    val isCredit = transaction.type == TransactionType.CREDIT

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("transaction_card_${transaction.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (isCredit) DueRedContainer else PaidGreenContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isCredit) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                    contentDescription = transaction.type.labelBangla,
                    tint = if (isCredit) DueRed else PaidGreen,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = transaction.type.labelBangla,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isCredit) DueRed else PaidGreen
                )
                Text(
                    text = BanglaFormatter.formatDateBangla(transaction.dateMillis),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (transaction.note.isNotBlank()) {
                    Text(
                        text = transaction.note,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = (if (isCredit) "+ " else "- ") + BanglaFormatter.formatTaka(transaction.amount),
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                fontWeight = FontWeight.Bold,
                color = if (isCredit) DueRed else PaidGreen
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddTransactionDialog(
    type: TransactionType,
    onDismiss: () -> Unit,
    onSave: (amount: Double, dateMillis: Long, note: String) -> Unit
) {
    val isCredit = type == TransactionType.CREDIT
    var amountText by rememberSaveable { mutableStateOf("") }
    var noteText by rememberSaveable { mutableStateOf("") }
    var selectedDateMillis by rememberSaveable { mutableLongStateOf(System.currentTimeMillis()) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var amountError by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (isCredit) DueRedContainer else PaidGreenContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isCredit) Icons.Rounded.AddCircleOutline else Icons.Rounded.CheckCircleOutline,
                        contentDescription = null,
                        tint = if (isCredit) DueRed else PaidGreen
                    )
                }
                Text(
                    text = type.labelBangla,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isCredit) DueRed else PaidGreen
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        if (BanglaFormatter.parseAmount(it) != null) amountError = false
                    },
                    label = { Text("টাকার পরিমাণ *") },
                    placeholder = { Text("যেমন: ৫০০") },
                    prefix = {
                        Text(
                            text = "৳ ",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    isError = amountError,
                    supportingText = if (amountError) {
                        { Text("সঠিক টাকার পরিমাণ লিখুন") }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("transaction_amount_input")
                )

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showDatePicker = true }
                        .testTag("transaction_date_picker_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "তারিখ",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = BanglaFormatter.formatDateBangla(selectedDateMillis),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.CalendarToday,
                            contentDescription = "তারিখ পরিবর্তন করুন",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("বিবরণ / নোট (ঐচ্ছিক)") },
                    placeholder = {
                        Text(if (isCredit) "যেমন: চাল, ডাল ও তেল" else "যেমন: নগদ জমা")
                    },
                    maxLines = 2,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("transaction_note_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = BanglaFormatter.parseAmount(amountText)
                    if (amount == null) {
                        amountError = true
                    } else {
                        onSave(amount, selectedDateMillis, noteText.trim())
                    }
                },
                modifier = Modifier
                    .heightIn(min = 50.dp)
                    .testTag("save_transaction_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isCredit) DueRed else EmeraldPrimary
                )
            ) {
                Text("সংরক্ষণ করুন", style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 50.dp)
            ) {
                Text("বাতিল", style = MaterialTheme.typography.labelLarge)
            }
        }
    )

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = BanglaFormatter.localMillisToUtcPickerMillis(selectedDateMillis)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utcMillis ->
                            selectedDateMillis = BanglaFormatter.utcPickerMillisToLocalMillis(utcMillis)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("ঠিক আছে", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("বাতিল", style = MaterialTheme.typography.labelLarge)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

private fun dialPhone(context: Context, phone: String) {
    val cleanPhone = BanglaFormatter.toAsciiDigits(phone).trim()
    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanPhone"))
    runCatching { context.startActivity(intent) }
}

private fun openWhatsAppReminder(
    context: Context,
    customerName: String,
    phone: String,
    dueAmount: Double
): Boolean {
    val waPhone = BanglaFormatter.formatPhoneForWhatsApp(phone)
    val message = BanglaFormatter.buildWhatsAppReminderMessage(customerName, dueAmount)
    val waUri = Uri.parse("https://wa.me/$waPhone?text=${Uri.encode(message)}")
    val waIntent = Intent(Intent.ACTION_VIEW, waUri)
    return try {
        context.startActivity(waIntent)
        true
    } catch (_: ActivityNotFoundException) {
        try {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            }
            context.startActivity(Intent.createChooser(shareIntent, "বার্তা পাঠান"))
            true
        } catch (_: Exception) {
            false
        }
    }
}
