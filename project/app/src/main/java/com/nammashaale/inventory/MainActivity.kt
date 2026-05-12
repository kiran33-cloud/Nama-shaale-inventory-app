package com.nammashaale.inventory
import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nammashaale.inventory.data.Asset
import com.nammashaale.inventory.data.AssetStatus
import com.nammashaale.inventory.data.IssueLog
import java.io.File

private val Green = Color(0xFF4CAF50)
private val Yellow = Color(0xFFFFC107)
private val Red = Color(0xFFF44336)
private val Ink = Color(0xFF172033)
private val Canvas = Color(0xFFF8FAFC)
private const val DemoUsername = "teacher"
private const val DemoPassword = "namma123"
private const val DemoGoogleEmail = "teacher@nammashaale.edu"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as NammaShaaleApp
        setContent {
            MaterialTheme {
                val viewModel: InventoryViewModel = viewModel(
                    factory = InventoryViewModel.Factory(app.repository)
                )
                NammaShaaleInventoryApp(viewModel)
            }
        }
    }
}

private enum class Screen(val title: String) {
    Login("Login"),
    Dashboard("Dashboard"),
    Audit("Quick Audit"),
    Issues("Issues"),
    Report("Report")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NammaShaaleInventoryApp(viewModel: InventoryViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var screen by remember { mutableStateOf(Screen.Login) }
    var isLoggedIn by remember { mutableStateOf(false) }
    var loggedInUser by remember { mutableStateOf("") }
    var loginError by remember { mutableStateOf<String?>(null) }
    var showAddAsset by remember { mutableStateOf(false) }
    var showCamera by remember { mutableStateOf(false) }
    var capturedPhoto by remember { mutableStateOf<String?>(null) }

    if (isLoggedIn && showCamera) {
        CameraCaptureScreen(
            onPhotoSaved = {
                capturedPhoto = it
                showCamera = false
                showAddAsset = true
            },
            onClose = {
                showCamera = false
                showAddAsset = true
            }
        )
        return
    }

    if (showAddAsset) {
        AddAssetDialog(
            photoUri = capturedPhoto,
            onTakePhoto = {
                showAddAsset = false
                showCamera = true
            },
            onDismiss = { showAddAsset = false },
            onSave = { name, serial, category ->
                viewModel.addAsset(name, serial, category, capturedPhoto)
                capturedPhoto = null
                showAddAsset = false
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Namma-Shaale Inventory", fontWeight = FontWeight.Bold)
                        Text(
                            text = if (isLoggedIn) "Signed in as $loggedInUser" else "Government school asset care",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                },
                actions = {
                    if (isLoggedIn) {
                        TextButton(onClick = {
                            isLoggedIn = false
                            loggedInUser = ""
                            screen = Screen.Login
                        }) {
                            Text("Logout")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Canvas)
            )
        },
        floatingActionButton = {
            if (isLoggedIn && screen == Screen.Dashboard) {
                FloatingActionButton(onClick = { showAddAsset = true }) {
                    Text("+", style = MaterialTheme.typography.headlineMedium)
                }
            }
        },
        containerColor = Canvas
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            TabRow(selectedTabIndex = screen.ordinal) {
                Screen.entries.forEach { item ->
                    Tab(
                        selected = screen == item,
                        onClick = {
                            if (isLoggedIn || item == Screen.Login) {
                                screen = item
                            } else {
                                screen = Screen.Login
                                loginError = "Please login to continue."
                            }
                        },
                        text = { Text(item.title) }
                    )
                }
            }

            when (screen) {
                Screen.Login -> LoginScreen(
                    error = loginError,
                    onPasswordLogin = { username, password ->
                        if (username.trim() == DemoUsername && password == DemoPassword) {
                            isLoggedIn = true
                            loggedInUser = username.trim()
                            loginError = null
                            screen = Screen.Dashboard
                        } else {
                            loginError = "Use username teacher and password namma123."
                        }
                    },
                    onGoogleEmailLogin = { email ->
                        val cleanEmail = email.trim()
                        if (cleanEmail.equals(DemoGoogleEmail, ignoreCase = true) || cleanEmail.endsWith("@gmail.com", ignoreCase = true)) {
                            isLoggedIn = true
                            loggedInUser = cleanEmail
                            loginError = null
                            screen = Screen.Dashboard
                        } else {
                            loginError = "Enter a Google email, for example teacher@nammashaale.edu or any @gmail.com address."
                        }
                    }
                )
                Screen.Dashboard -> DashboardScreen(
                    uiState = uiState,
                    onStartAudit = { screen = Screen.Audit },
                    onLogIssue = { screen = Screen.Issues },
                    onReport = {
                        viewModel.generateReport()
                        screen = Screen.Report
                    }
                )
                Screen.Audit -> QuickAuditScreen(
                    assets = uiState.assets,
                    draft = uiState.auditDraft,
                    onChange = viewModel::updateDraft,
                    onSave = viewModel::saveAudit
                )
                Screen.Issues -> IssuesScreen(
                    assets = uiState.assets,
                    issues = uiState.issues,
                    onLogIssue = viewModel::logIssue,
                    onResolvedChange = viewModel::setIssueResolved
                )
                Screen.Report -> ReportScreen(
                    report = uiState.generatedReport,
                    onGenerate = viewModel::generateReport,
                    onShare = { shareReport(context, uiState.generatedReport) }
                )
            }
        }
    }
}

@Composable
private fun LoginScreen(
    error: String?,
    onPasswordLogin: (String, String) -> Unit,
    onGoogleEmailLogin: (String) -> Unit
) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var googleEmail by remember { mutableStateOf("") }

    Surface(modifier = Modifier.fillMaxSize(), color = Canvas) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(Modifier.size(72.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF0F766E)))
            Spacer(Modifier.height(18.dp))
            Text("Namma-Shaale Inventory", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Teacher Login", color = Color(0xFF64748B))
            Spacer(Modifier.height(22.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = Color.White
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Google Email", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = googleEmail,
                        onValueChange = { googleEmail = it },
                        label = { Text("Google email") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Button(
                        onClick = { onGoogleEmailLogin(googleEmail) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = googleEmail.isNotBlank()
                    ) {
                        Text("Continue with Google Email")
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.weight(1f).height(1.dp).background(Color(0xFFE2E8F0)))
                        Text("  or  ", color = Color(0xFF64748B), style = MaterialTheme.typography.bodySmall)
                        Box(Modifier.weight(1f).height(1.dp).background(Color(0xFFE2E8F0)))
                    }
                    Text("Username Login", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("Username") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation()
                    )
                    if (error != null) {
                        Text(error, color = Red, style = MaterialTheme.typography.bodySmall)
                    }
                    Button(
                        onClick = { onPasswordLogin(username, password) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = username.isNotBlank() && password.isNotBlank()
                    ) {
                        Text("Login")
                    }
                    Text(
                        "Demo: teacher@nammashaale.edu or teacher / namma123",
                        color = Color(0xFF64748B),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardScreen(
    uiState: InventoryUiState,
    onStartAudit: () -> Unit,
    onLogIssue: () -> Unit,
    onReport: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Welcome, Teacher", style = MaterialTheme.typography.headlineSmall, color = Ink)
            Text("Track school assets, repairs, and monthly health checks.", color = Color(0xFF556070))
        }
        item {
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard("Total Assets", uiState.totalAssets.toString(), Color(0xFF2563EB))
                StatCard("Healthy", uiState.healthyAssets.toString(), Green)
                StatCard("Needs Attention", uiState.attentionAssets.toString(), Red)
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onStartAudit) { Text("Start Audit") }
                OutlinedButton(onClick = onLogIssue) { Text("Log Issue") }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(onClick = onReport, modifier = Modifier.fillMaxWidth()) {
                Text("Generate SDMC Report")
            }
        }
        if (uiState.assets.isEmpty()) {
            item {
                EmptyState("No items logged yet. Tap + to add your first asset.")
            }
        } else {
            items(uiState.assets) { asset ->
                AssetCard(asset)
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, color: Color) {
    Card(
        modifier = Modifier.width(168.dp),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(Modifier.padding(16.dp)) {
            Box(Modifier.size(12.dp).clip(CircleShape).background(color))
            Spacer(Modifier.height(16.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(label, color = Color(0xFF64748B))
        }
    }
}

@Composable
private fun AssetCard(asset: Asset) {
    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f)) {
                Text(asset.name, fontWeight = FontWeight.SemiBold)
                Text("${asset.category}  ${asset.serialNumber}", color = Color(0xFF64748B))
            }
            AssistChip(
                onClick = {},
                label = { Text(asset.currentStatus.name) },
                colors = androidx.compose.material3.AssistChipDefaults.assistChipColors(
                    labelColor = statusColor(asset.currentStatus)
                )
            )
        }
    }
}

@Composable
private fun QuickAuditScreen(
    assets: List<Asset>,
    draft: Map<Int, AssetStatus>,
    onChange: (Int, AssetStatus) -> Unit,
    onSave: () -> Unit
) {
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text("Monthly Quick Audit", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Tap one status per item, then save all checks together.", color = Color(0xFF64748B))
            }
            if (assets.isEmpty()) {
                item { EmptyState("Add assets before starting an audit.") }
            }
            items(assets) { asset ->
                val selected = draft[asset.id] ?: asset.currentStatus
                AuditRow(asset, selected) { onChange(asset.id, it) }
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
        Button(
            onClick = onSave,
            enabled = draft.isNotEmpty(),
            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp).fillMaxWidth()
        ) {
            Text("Save All Checks (${draft.size})")
        }
    }
}

@Composable
private fun AuditRow(asset: Asset, selected: AssetStatus, onSelect: (AssetStatus) -> Unit) {
    Card(shape = RoundedCornerShape(8.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(asset.name, fontWeight = FontWeight.SemiBold)
                Text(asset.category, color = Color(0xFF64748B))
            }
            StatusButton("G", Green, selected == AssetStatus.GREEN) { onSelect(AssetStatus.GREEN) }
            Spacer(Modifier.width(6.dp))
            StatusButton("Y", Yellow, selected == AssetStatus.YELLOW) { onSelect(AssetStatus.YELLOW) }
            Spacer(Modifier.width(6.dp))
            StatusButton("R", Red, selected == AssetStatus.RED) { onSelect(AssetStatus.RED) }
        }
    }
}

@Composable
private fun StatusButton(label: String, color: Color, selected: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.size(46.dp),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) color else Color(0xFFE5E7EB),
            contentColor = if (selected) Color.White else Color(0xFF334155)
        ),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
    ) {
        Text(label, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun IssuesScreen(
    assets: List<Asset>,
    issues: List<IssueLog>,
    onLogIssue: (Int, String, String) -> Unit,
    onResolvedChange: (Int, Boolean) -> Unit
) {
    var selectedAssetId by remember { mutableStateOf(assets.firstOrNull()?.id ?: 0) }
    var issueType by remember { mutableStateOf("Damaged") }
    var reason by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Log Issue", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            if (assets.isEmpty()) {
                EmptyState("Add an asset before logging issues.")
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssetPicker(assets, selectedAssetId) { selectedAssetId = it }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ChoiceChip("Damaged", issueType == "Damaged") { issueType = "Damaged" }
                        ChoiceChip("Lost", issueType == "Lost") { issueType = "Lost" }
                    }
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Reason or details") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
                    )
                    Button(
                        onClick = {
                            onLogIssue(selectedAssetId, issueType, reason)
                            reason = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Issue")
                    }
                }
            }
        }
        item {
            Text("Repair List", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        if (issues.isEmpty()) {
            item { EmptyState("No issues logged yet.") }
        } else {
            items(issues) { issue ->
                IssueCard(issue, assets.firstOrNull { it.id == issue.assetId }, onResolvedChange)
            }
        }
    }
}

@Composable
private fun AssetPicker(assets: List<Asset>, selectedId: Int, onSelected: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        assets.forEach { asset ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSelected(asset.id) }
                    .background(if (selectedId == asset.id) Color(0xFFE0F2FE) else Color.White)
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(asset.name, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                Text(asset.category, color = Color(0xFF64748B))
            }
        }
    }
}

@Composable
private fun ChoiceChip(text: String, selected: Boolean, onClick: () -> Unit) {
    AssistChip(onClick = onClick, label = { Text(text) }, enabled = true)
}

@Composable
private fun IssueCard(issue: IssueLog, asset: Asset?, onResolvedChange: (Int, Boolean) -> Unit) {
    Card(shape = RoundedCornerShape(8.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(asset?.name ?: "Unknown asset", fontWeight = FontWeight.SemiBold)
                Text("${issue.issueType}: ${issue.reason}", color = Color(0xFF64748B))
            }
            Checkbox(
                checked = issue.isResolved,
                onCheckedChange = { onResolvedChange(issue.id, it) }
            )
        }
    }
}

@Composable
private fun ReportScreen(report: String, onGenerate: () -> Unit, onShare: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("SDMC Summary Report", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onGenerate) { Text("Generate") }
            OutlinedButton(onClick = onShare, enabled = report.isNotBlank()) { Text("Share") }
        }
        Surface(
            modifier = Modifier.fillMaxWidth().weight(1f),
            shape = RoundedCornerShape(8.dp),
            color = Color.White
        ) {
            Text(
                text = report.ifBlank { "Generate a report after adding assets or completing an audit." },
                modifier = Modifier.padding(16.dp),
                color = Ink
            )
        }
    }
}

@Composable
private fun AddAssetDialog(
    photoUri: String?,
    onTakePhoto: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var serial by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Asset") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Asset name") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(serial, { serial = it }, label = { Text("Serial number") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(category, { category = it }, label = { Text("Category") }, modifier = Modifier.fillMaxWidth())
                OutlinedButton(onClick = onTakePhoto, modifier = Modifier.fillMaxWidth()) {
                    Text(if (photoUri == null) "Take Photo" else "Retake Photo")
                }
                if (photoUri != null) {
                    Text("Photo saved", color = Green, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name, serial, category) }, enabled = name.isNotBlank() && category.isNotBlank()) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun CameraCaptureScreen(onPhotoSaved: (String) -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
    }

    if (!hasPermission) {
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("Camera permission is needed to attach asset photos.")
            Spacer(Modifier.height(12.dp))
            Button(onClick = { launcher.launch(Manifest.permission.CAMERA) }) { Text("Allow Camera") }
            TextButton(onClick = onClose) { Text("Back") }
        }
        return
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    val imageCapture = remember { ImageCapture.Builder().build() }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            factory = { viewContext ->
                val previewView = PreviewView(viewContext)
                val cameraProviderFuture = ProcessCameraProvider.getInstance(viewContext)
                cameraProviderFuture.addListener({
                    val cameraProvider = cameraProviderFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        imageCapture
                    )
                }, ContextCompat.getMainExecutor(viewContext))
                previewView
            },
            modifier = Modifier.fillMaxSize()
        )
        Row(
            Modifier.align(Alignment.BottomCenter).padding(24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(onClick = onClose) { Text("Cancel") }
            Button(onClick = {
                val photoFile = createPhotoFile(context)
                val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()
                imageCapture.takePicture(
                    outputOptions,
                    ContextCompat.getMainExecutor(context),
                    object : ImageCapture.OnImageSavedCallback {
                        override fun onError(exception: ImageCaptureException) = Unit
                        override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                            onPhotoSaved(Uri.fromFile(photoFile).toString())
                        }
                    }
                )
            }) {
                Text("Capture")
            }
        }
    }
}

@Composable
private fun EmptyState(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = Color.White
    ) {
        Column(
            Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(Modifier.size(56.dp).clip(CircleShape).background(Color(0xFFE0F2FE)))
            Spacer(Modifier.height(12.dp))
            Text(text, color = Color(0xFF64748B))
        }
    }
}

private fun statusColor(status: AssetStatus): Color = when (status) {
    AssetStatus.GREEN -> Green
    AssetStatus.YELLOW -> Yellow
    AssetStatus.RED -> Red
}

private fun createPhotoFile(context: Context): File {
    val dir = File(context.filesDir, "asset_photos").apply { mkdirs() }
    return File(dir, "asset_${System.currentTimeMillis()}.jpg")
}

private fun shareReport(context: Context, report: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Namma-Shaale Inventory Report")
        putExtra(Intent.EXTRA_TEXT, report)
    }
    context.startActivity(Intent.createChooser(intent, "Share SDMC report"))
}
