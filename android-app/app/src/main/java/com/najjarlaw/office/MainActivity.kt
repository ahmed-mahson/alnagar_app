package com.najjarlaw.office

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.CompositionLocalProvider
import com.najjarlaw.office.data.CaseRecord
import com.najjarlaw.office.data.DocumentRecord
import com.najjarlaw.office.data.HearingRecord
import com.najjarlaw.office.data.InvoiceRecord
import com.najjarlaw.office.data.LawRepository
import com.najjarlaw.office.data.PortalData
import com.najjarlaw.office.data.Profile
import com.najjarlaw.office.data.SupabaseClient
import com.najjarlaw.office.data.SupabaseSession
import kotlinx.coroutines.launch
import java.util.Locale

private val Gold = Color(0xFFD9A441)
private val GoldSoft = Color(0xFFE7C477)
private val Background = Color(0xFF101216)
private val Surface = Color(0xFF191B20)
private val SurfaceLight = Color(0xFF1B1D23)
private val Border = Color(0xFF2D3038)
private val Cream = Color(0xFFF5F0E6)
private val Mint = Color(0xFF79B9A4)

// Cairo is the app-wide typeface. The family ships 600/700/800; normal and
// medium weights intentionally map to Cairo 600 so body text stays legible.
private val CairoFamily = FontFamily(
    Font(R.font.cairo_600, FontWeight.Normal),
    Font(R.font.cairo_600, FontWeight.Medium),
    Font(R.font.cairo_600, FontWeight.SemiBold),
    Font(R.font.cairo_700, FontWeight.Bold),
    Font(R.font.cairo_800, FontWeight.ExtraBold),
    Font(R.font.cairo_800, FontWeight.Black)
)

private val AppTypography: Typography = with(Typography()) {
    Typography(
        displayLarge = displayLarge.copy(fontFamily = CairoFamily),
        displayMedium = displayMedium.copy(fontFamily = CairoFamily),
        displaySmall = displaySmall.copy(fontFamily = CairoFamily),
        headlineLarge = headlineLarge.copy(fontFamily = CairoFamily),
        headlineMedium = headlineMedium.copy(fontFamily = CairoFamily),
        headlineSmall = headlineSmall.copy(fontFamily = CairoFamily),
        titleLarge = titleLarge.copy(fontFamily = CairoFamily),
        titleMedium = titleMedium.copy(fontFamily = CairoFamily),
        titleSmall = titleSmall.copy(fontFamily = CairoFamily),
        bodyLarge = bodyLarge.copy(fontFamily = CairoFamily),
        bodyMedium = bodyMedium.copy(fontFamily = CairoFamily),
        bodySmall = bodySmall.copy(fontFamily = CairoFamily),
        labelLarge = labelLarge.copy(fontFamily = CairoFamily),
        labelMedium = labelMedium.copy(fontFamily = CairoFamily),
        labelSmall = labelSmall.copy(fontFamily = CairoFamily)
    )
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NajjarLawRoot()
        }
    }
}

@Composable
private fun NajjarLawRoot() {
    val context = LocalContext.current
    val client = remember { SupabaseClient(context) }
    val repository = remember { LawRepository(client) }
    var session by remember { mutableStateOf(client.session) }
    val scope = rememberCoroutineScope()

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Gold,
            background = Background,
            surface = Surface,
            onBackground = Cream,
            onSurface = Cream
        ),
        typography = AppTypography
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            if (session == null) {
                AuthScreen(
                    client = client,
                    onAuthenticated = { session = it }
                )
            } else {
                AccountGate(
                    repository = repository,
                    session = session!!,
                    onSignOut = {
                        scope.launch {
                            client.signOut()
                            session = null
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun AuthScreen(client: SupabaseClient, onAuthenticated: (SupabaseSession) -> Unit) {
    var identifier by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isSignUp by remember { mutableStateOf(false) }
    var rememberLogin by remember { mutableStateOf(true) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val canSubmit = !loading && password.length >= 6 && (if (isSignUp) {
        username.trim().length >= 3 && phone.trim().length >= 7
    } else {
        identifier.trim().isNotEmpty()
    })

    Box(
        modifier = Modifier.fillMaxSize().background(Background),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(R.drawable.logo),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(360.dp).alpha(0.04f)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(R.drawable.logo),
                contentDescription = "شعار المكتب",
                modifier = Modifier.size(96.dp)
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "مكتب المحامي د/عبدالناصر النجار",
                color = Cream,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
            Text("بوابة الموكل", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(28.dp))
            Text(
                if (isSignUp) "إنشاء حساب جديد" else "تسجيل الدخول",
                color = Cream,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.End
            )
            Spacer(Modifier.height(14.dp))

            if (isSignUp) {
                AuthField(
                    value = username,
                    onValueChange = { username = it },
                    label = "اسم المستخدم",
                    keyboardType = KeyboardType.Text
                )
                Spacer(Modifier.height(10.dp))
                AuthField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = "رقم الجوال",
                    keyboardType = KeyboardType.Phone
                )
            } else {
                AuthField(
                    value = identifier,
                    onValueChange = { identifier = it },
                    label = "اسم المستخدم أو رقم الجوال",
                    keyboardType = KeyboardType.Text
                )
            }
            Spacer(Modifier.height(10.dp))
            AuthField(
                value = password,
                onValueChange = { password = it },
                label = "كلمة المرور",
                keyboardType = KeyboardType.Password,
                isPassword = true
            )

            if (!isSignUp) {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { rememberLogin = !rememberLogin },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = rememberLogin,
                        onCheckedChange = { rememberLogin = it },
                        colors = CheckboxDefaults.colors(checkedColor = Gold, uncheckedColor = Color(0xFF9C9DA4), checkmarkColor = Background)
                    )
                    Text("حفظ تسجيل الدخول", color = Color(0xFFD9D5CB), fontSize = 12.sp)
                }
            }

            if (error != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    error!!,
                    color = Color(0xFFFF8A80),
                    fontSize = 12.sp,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Start
                )
            }
            if (notice != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    notice!!,
                    color = Mint,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Start
                )
            }

            Spacer(Modifier.height(18.dp))
            Button(
                onClick = {
                    scope.launch {
                        loading = true
                        error = null
                        notice = null
                        try {
                            if (isSignUp) {
                                client.register(username, phone, password)
                                identifier = username.trim()
                                password = ""
                                isSignUp = false
                                notice = "تم إنشاء الحساب. حسابك الآن بانتظار اعتماد مسؤول النظام، وبعدها يمكنك تسجيل الدخول."
                            } else {
                                val session = client.signIn(identifier.trim(), password)
                                if (!rememberLogin) {
                                    client.clearSavedSession(keepInMemory = true)
                                }
                                onAuthenticated(session)
                            }
                        } catch (e: Exception) {
                            error = friendlyAuthError(e)
                        } finally {
                            loading = false
                        }
                    }
                },
                enabled = canSubmit,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Background),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = Background,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        if (isSignUp) "إنشاء الحساب" else "دخول",
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            TextButton(onClick = {
                isSignUp = !isSignUp
                error = null
                notice = null
            }) {
                Text(
                    if (isSignUp) "لدي حساب بالفعل" else "إنشاء حساب جديد",
                    color = Gold,
                    fontSize = 12.sp
                )
            }
            Text(
                if (isSignUp) {
                    "تُراجع الحسابات الجديدة من مسؤول النظام قبل التفعيل."
                } else {
                    "أدخل اسم المستخدم أو رقم الجوال وكلمة المرور."
                },
                color = Color(0xFF85878E),
                fontSize = 10.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

private enum class AccountState { Loading, Approved, Pending, Rejected, Failed }

@Composable
private fun AccountGate(
    repository: LawRepository,
    session: SupabaseSession,
    onSignOut: () -> Unit
) {
    var state by remember(session.userId) { mutableStateOf(AccountState.Loading) }
    var error by remember(session.userId) { mutableStateOf<String?>(null) }
    var reloadKey by remember(session.userId) { mutableStateOf(0) }

    LaunchedEffect(session.userId, reloadKey) {
        state = AccountState.Loading
        error = null
        runCatching { repository.loadProfile() }
            .onSuccess { profile ->
                state = when (profile?.status) {
                    "approved" -> AccountState.Approved
                    "rejected" -> AccountState.Rejected
                    else -> AccountState.Pending
                }
            }
            .onFailure {
                error = it.message
                state = AccountState.Failed
            }
    }

    when (state) {
        AccountState.Loading -> Box(
            modifier = Modifier.fillMaxSize().background(Background),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = Gold)
        }
        AccountState.Approved -> NajjarLawApp(repository = repository, onSignOut = onSignOut)
        AccountState.Pending -> AccountStatusScreen(
            title = "حسابك قيد المراجعة",
            message = "تم إنشاء حسابك بنجاح، وهو الآن بانتظار اعتماد مسؤول النظام. يمكنك الدخول إلى البوابة مباشرة بعد الموافقة.",
            symbol = "⏳",
            accent = Gold,
            onSignOut = onSignOut,
            onRetry = { reloadKey++ }
        )
        AccountState.Rejected -> AccountStatusScreen(
            title = "تم رفض الحساب",
            message = "لم يتم اعتماد حسابك من مسؤول النظام. يرجى التواصل مع مكتب المحامي للاستفسار.",
            symbol = "✕",
            accent = Color(0xFFFF8A80),
            onSignOut = onSignOut
        )
        AccountState.Failed -> AccountStatusScreen(
            title = "تعذر التحقق من الحساب",
            message = error ?: "تعذر الاتصال بالخادم. تحقق من اتصالك بالإنترنت ثم أعد المحاولة.",
            symbol = "!",
            accent = Color(0xFFE0B15A),
            onSignOut = onSignOut,
            onRetry = { reloadKey++ }
        )
    }
}

@Composable
private fun AccountStatusScreen(
    title: String,
    message: String,
    symbol: String,
    accent: Color,
    onSignOut: () -> Unit,
    onRetry: (() -> Unit)? = null
) {
    Box(
        modifier = Modifier.fillMaxSize().background(Background),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(R.drawable.logo),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(340.dp).alpha(0.04f)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 30.dp, vertical = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(84.dp)
                    .background(accent.copy(alpha = 0.14f), CircleShape)
                    .border(1.dp, accent.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(symbol, color = accent, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
            }
            Spacer(Modifier.height(20.dp))
            Text(
                title,
                color = Cream,
                fontSize = 21.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(10.dp))
            Text(
                message,
                color = Color(0xFFA8A9AF),
                fontSize = 13.sp,
                lineHeight = 21.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(26.dp))
            if (onRetry != null) {
                Button(
                    onClick = onRetry,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Background),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("تحديث الحالة", fontWeight = FontWeight.ExtraBold)
                }
                Spacer(Modifier.height(10.dp))
            }
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFF8A80)),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("تسجيل الخروج", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun AuthField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType,
    isPassword: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
        modifier = Modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Cream,
            unfocusedTextColor = Cream,
            focusedBorderColor = Gold,
            unfocusedBorderColor = Border,
            focusedLabelColor = Gold,
            unfocusedLabelColor = Color(0xFF9C9DA4),
            cursorColor = Gold
        )
    )
}

private fun friendlyAuthError(error: Exception): String {
    val message = error.message.orEmpty()
    return when {
        message.contains("IDENTIFIER_NOT_FOUND") ->
            "لا يوجد حساب بهذا اسم المستخدم أو رقم الجوال."
        message.contains("USERNAME_TAKEN") ->
            "اسم المستخدم مستخدم بالفعل."
        message.contains("PHONE_TAKEN") ->
            "رقم الجوال مسجّل بالفعل."
        message.contains("IDENTIFIER_TAKEN") ->
            "اسم المستخدم أو رقم الجوال مسجّل مسبقًا."
        message.contains("USERNAME_NUMERIC") ->
            "لا يمكن أن يكون اسم المستخدم أرقامًا فقط."
        message.contains("USERNAME_INVALID") ->
            "اسم المستخدم يجب أن يكون بين 3 و40 حرفًا."
        message.contains("PHONE_INVALID") ->
            "رقم الجوال غير صالح."
        message.contains("PASSWORD_TOO_SHORT") ->
            "كلمة المرور يجب أن تكون 6 أحرف على الأقل."
        message.contains("Invalid login credentials", ignoreCase = true) ->
            "اسم المستخدم أو كلمة المرور غير صحيحة."
        message.contains("already registered", ignoreCase = true) ->
            "هذا الحساب مسجّل مسبقًا."
        message.contains("Password should be", ignoreCase = true) ->
            "كلمة المرور ضعيفة (6 أحرف على الأقل)."
        else -> message.ifBlank { "تعذر الاتصال بالخادم." }
    }
}

private enum class Tab(val title: String, val icon: ImageVector) {
    Home("الرئيسية", Icons.Filled.Home),
    Cases("القضايا", Icons.Filled.AccountBalance),
    Calendar("التقويم", Icons.Filled.CalendarMonth),
    Documents("المستندات", Icons.Filled.Description),
    Profile("حسابي", Icons.Filled.Person)
}

@Composable
private fun NajjarLawApp(
    repository: LawRepository,
    onSignOut: () -> Unit
) {
    var showAdminUsers by remember { mutableStateOf(false) }

    if (showAdminUsers) {
        AdminUsersScreen(
            repository = repository,
            onBack = { showAdminUsers = false }
        )
        return
    }

    var selectedTab by remember { mutableStateOf(Tab.Home) }
    var data by remember { mutableStateOf(PortalData.Empty) }
    var loading by remember { mutableStateOf(true) }
    var syncError by remember { mutableStateOf<String?>(null) }
    var bookingMessage by remember { mutableStateOf<String?>(null) }
    val isWide = LocalConfiguration.current.screenWidthDp >= 600
    val scope = rememberCoroutineScope()
    suspend fun refresh() {
        loading = true
        runCatching { repository.loadPortal() }
            .onSuccess {
                data = it
                syncError = null
            }
            .onFailure {
                syncError = it.message
            }
        loading = false
    }

    LaunchedEffect(repository) { refresh() }

    Scaffold(
        containerColor = Background,
        bottomBar = {
            NavigationBar(
                containerColor = Color(0xFF15171B),
                tonalElevation = 10.dp
            ) {
                Tab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        icon = { Icon(tab.icon, contentDescription = tab.title) },
                        label = { Text(tab.title, fontSize = if (isWide) 12.sp else 10.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Gold,
                            selectedTextColor = Gold,
                            indicatorColor = Color(0x332D3038),
                            unselectedIconColor = Color(0xFF96989F),
                            unselectedTextColor = Color(0xFF96989F)
                        )
                    )
                }
            }
        }
    ) { padding ->
        ScreenFrame(modifier = Modifier.padding(padding)) {
            when (selectedTab) {
                Tab.Home -> HomeScreen(
                    data = data,
                    loading = loading,
                    syncError = syncError,
                    onNavigate = { selectedTab = it }
                )
                Tab.Cases -> CasesScreen(
                    cases = data.cases,
                    loading = loading,
                    canManage = data.profile?.role == "admin" || data.profile?.role == "lawyer" || data.profile?.role == "assistant",
                    onAddCase = { number: String, title: String, court: String, status: String ->
                        scope.launch {
                            syncError = runCatching {
                                repository.createCase(number, title, court, status)
                            }.exceptionOrNull()?.message
                            refresh()
                        }
                    }
                )
                Tab.Calendar -> CalendarScreen(
                    hearings = data.hearings,
                    cases = data.cases,
                    canManage = data.profile?.role == "admin" || data.profile?.role == "lawyer" || data.profile?.role == "assistant",
                    onAddHearing = { caseId: String, at: String, room: String, purpose: String ->
                        scope.launch {
                            syncError = runCatching {
                                repository.createHearing(caseId, at, room, purpose)
                            }.exceptionOrNull()?.message
                            refresh()
                        }
                    }
                )
                Tab.Documents -> DocumentsScreen(
                    documents = data.documents,
                    canManage = data.profile?.role == "admin" || data.profile?.role == "lawyer" || data.profile?.role == "assistant",
                    onAddDocument = { title: String, category: String ->
                        scope.launch {
                            syncError = runCatching {
                                repository.createDocument(title, category)
                            }.exceptionOrNull()?.message
                            refresh()
                        }
                    }
                )
                Tab.Profile -> ProfileScreen(
                    profile = data.profile,
                    invoices = data.invoices,
                    bookingMessage = bookingMessage,
                    onBookConsultation = { type: String, subject: String, details: String ->
                        scope.launch {
                            val submitted = runCatching {
                                repository.requestConsultation(
                                    mode = consultationMode(type),
                                    subject = subject,
                                    details = details
                                )
                            }.getOrDefault(false)
                            bookingMessage = if (submitted) "تم إرسال طلب الاستشارة بنجاح." else "تعذر إرسال الطلب."
                            refresh()
                        }
                    },
                    onAddInvoice = { number: String, total: Double, paid: Double, status: String ->
                        scope.launch {
                            syncError = runCatching {
                                repository.createInvoice(number, total, paid, status)
                            }.exceptionOrNull()?.message
                            refresh()
                        }
                    },
                    onSaveProfile = { fullName: String, username: String, phone: String ->
                        scope.launch {
                            syncError = runCatching {
                                repository.updateMyProfile(fullName, username, phone)
                            }.exceptionOrNull()?.let { friendlyAuthError(it as? Exception ?: Exception(it.message)) }
                            refresh()
                        }
                    },
                    onChangePassword = { newPassword: String ->
                        scope.launch {
                            syncError = runCatching {
                                repository.updatePassword(newPassword)
                            }.exceptionOrNull()?.let { friendlyAuthError(it as? Exception ?: Exception(it.message)) }
                        }
                    },
                    onManageUsers = { showAdminUsers = true },
                    onSignOut = onSignOut
                )
            }
        }
    }
}

@Composable
private fun ScreenFrame(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Background)
    ) {
        Image(
            painter = painterResource(R.drawable.logo),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(300.dp)
                .align(Alignment.Center)
                .offset(y = 24.dp)
                .alpha(0.055f)
        )
        content()
    }
}

@Composable
private fun PageColumn(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        content = content
    )
}

@Composable
private fun Header(title: String, subtitle: String? = null) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(R.drawable.logo),
            contentDescription = "شعار المكتب",
            modifier = Modifier.size(48.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
            if (subtitle != null) {
                Text(subtitle, color = Color(0xFF9C9DA4), fontSize = 11.sp, textAlign = TextAlign.Start)
            }
            Text(
                title,
                color = Cream,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Start
            )
        }
    }
}

@Composable
private fun HomeScreen(
    data: PortalData,
    loading: Boolean,
    syncError: String?,
    onNavigate: (Tab) -> Unit
) {
    val cases = data.cases
    val hearings = data.hearings
    val documents = data.documents
    val activeCases = cases.count { it.status != "closed" && it.status != "archived" }
    val nextHearing = hearings.firstOrNull { it.status == "scheduled" } ?: hearings.firstOrNull()

    PageColumn {
        Header(
            "مكتب المحامي د/عبدالناصر النجار",
            "بوابة الموكل"
        )

        ConnectionNote(syncError)

        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceLight),
            shape = RoundedCornerShape(24.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Border)
        ) {
            Row(
                modifier = Modifier.padding(20.dp).heightIn(min = 138.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(R.drawable.logo),
                    contentDescription = null,
                    modifier = Modifier.size(105.dp).alpha(0.92f)
                )
                Spacer(Modifier.width(12.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.Start
                ) {
                    Text(
                        "مرحبًا، ${firstName(data.profile)}",
                        color = Gold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Start
                    )
                    Text(
                        "ملفك القانوني\nفي مكان واحد",
                        color = Color(0xFFFCF8F0),
                        fontSize = 25.sp,
                        lineHeight = 32.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Start
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "تابع خطوتك القادمة واطّلع على مستجدات قضاياك.",
                        color = Color(0xFFA8A9AF),
                        fontSize = 12.sp,
                        lineHeight = 19.sp,
                        textAlign = TextAlign.Start
                    )
                }
            }
        }

        SectionTitle("نظرة سريعة")
        Row(
            modifier = Modifier.fillMaxWidth().background(Surface, RoundedCornerShape(18.dp))
                .border(1.dp, Border, RoundedCornerShape(18.dp)).padding(vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Stat(activeCases.twoDigits(), "قضايا نشطة")
            Stat(hearings.count { it.status == "scheduled" }.twoDigits(), "جلسة قادمة")
            Stat(documents.size.twoDigits(), "مستندات")
        }

        SectionTitle("الإجراءات السريعة")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            QuickAction("قضاياي", "⚖", Modifier.weight(1f)) { onNavigate(Tab.Cases) }
            QuickAction("المستندات", "▤", Modifier.weight(1f)) { onNavigate(Tab.Documents) }
            QuickAction("احجز استشارة", "+", Modifier.weight(1f)) { onNavigate(Tab.Profile) }
        }

        SectionTitle("أقرب جلسة", "عرض التقويم") { onNavigate(Tab.Calendar) }
        if (nextHearing == null) {
            EmptyState("لا توجد جلسات مجدولة بعد.")
        } else {
            NextHearingCard(hearing = nextHearing) { onNavigate(Tab.Calendar) }
        }

        SectionTitle("قضاياي", "عرض الكل") { onNavigate(Tab.Cases) }
        if (cases.isEmpty()) {
            EmptyState("لا توجد قضايا مضافة بعد.")
        } else {
            cases.take(2).forEach { case ->
                CaseRow(
                    title = case.title,
                    number = case.caseNumber,
                    status = statusLabel(case.status),
                    accent = if (case.status == "active") Gold else Mint
                )
            }
        }
    }
}

@Composable
private fun ConnectionNote(error: String?) {
    if (error.isNullOrBlank()) return
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF17191E)),
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF272930))
    ) {
        Text(
            error.take(180),
            color = Color(0xFFE0B15A),
            fontSize = 11.sp,
            textAlign = TextAlign.Start,
            modifier = Modifier.fillMaxWidth().padding(12.dp)
        )
    }
}

@Composable
private fun SectionTitle(title: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            color = Cream,
            fontSize = 17.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Start
        )
        if (action != null) {
            Text(
                action,
                color = Gold,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { onAction?.invoke() }
            )
        }
    }
}

@Composable
private fun Stat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(88.dp)) {
        Text(value, color = Gold, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
        Text(label, color = Color(0xFF95969D), fontSize = 11.sp)
    }
}

@Composable
private fun QuickAction(
    label: String,
    icon: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.height(92.dp).clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1C22)),
        shape = RoundedCornerShape(17.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF2B2D34))
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.Start
        ) {
            Text(icon, color = Gold, fontSize = 23.sp)
            Text(label, color = Color(0xFFEAE6DD), fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Start)
        }
    }
}

@Composable
private fun NextHearingCard(hearing: HearingRecord, onClick: () -> Unit) {
    val (day, month, time) = splitDate(hearing.scheduledAt)
    val title = hearing.caseTitle ?: hearing.purpose ?: "جلسة"
    val place = hearing.courtroom ?: "—"

    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = GoldSoft),
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            modifier = Modifier.padding(15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.size(58.dp, 67.dp)
                    .background(Color(0xFF17191E), RoundedCornerShape(14.dp)),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(day, color = Color(0xFFF8E6B8), fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
                Text(month, color = Color(0xFFB7A878), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(13.dp))
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                Text(title, color = Color(0xFF1C1B18), fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Start)
                Text("$place · $time", color = Color(0xFF655331), fontSize = 11.sp, textAlign = TextAlign.Start)
            }
            Spacer(Modifier.width(8.dp))
            Text("›", color = Color(0xFF8F7131), fontSize = 26.sp)
        }
    }
}

@Composable
private fun CaseRow(title: String, number: String, status: String, accent: Color) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Surface),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Border)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(Modifier.width(4.dp).height(43.dp).background(accent, RoundedCornerShape(3.dp)))
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                Text(title, color = Cream, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Start)
                Text("رقم الملف $number", color = Color(0xFF8E9097), fontSize = 11.sp, textAlign = TextAlign.Start)
            }
            Spacer(Modifier.width(10.dp))
            Text(status, color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun CasesScreen(
    cases: List<CaseRecord>,
    loading: Boolean,
    canManage: Boolean,
    onAddCase: (String, String, String, String) -> Unit
) {
    var showAdd by remember { mutableStateOf(false) }
    var number by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var court by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("active") }

    PageColumn {
        Header("قضاياي", "سجل القضايا وحالتها")
        SummaryBanner(cases.size.twoDigits(), "إجمالي القضايا", "حسب السجل الحالي")

        if (canManage) {
            Button(
                onClick = { showAdd = !showAdd },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Background),
                shape = RoundedCornerShape(14.dp)
            ) { Text(if (showAdd) "إغلاق" else "إضافة قضية جديدة", fontWeight = FontWeight.ExtraBold) }
        }

        if (showAdd && canManage) {
            InputCard {
                AppField(number, { number = it }, "رقم القضية")
                AppField(title, { title = it }, "عنوان القضية")
                AppField(court, { court = it }, "المحكمة")
                StatusChips(listOf("active" to "نشطة", "pending" to "قريبة", "closed" to "مغلقة"), status) { status = it }
                Button(
                    onClick = {
                        if (number.isNotBlank() && title.isNotBlank()) {
                            onAddCase(number, title, court, status)
                            number = ""; title = ""; court = ""; status = "active"; showAdd = false
                        }
                    },
                    enabled = number.isNotBlank() && title.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Background),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("حفظ القضية", fontWeight = FontWeight.Bold) }
            }
        }

        if (!loading && cases.isEmpty()) EmptyState("لا توجد قضايا مضافة بعد.")

        cases.forEach { case ->
            CaseDetailCard(
                title = case.title,
                number = case.caseNumber,
                court = case.court ?: "—",
                status = statusLabel(case.status),
                progress = case.progress.coerceIn(0, 100) / 100f,
                accent = if (case.status == "active") Gold else Mint
            )
        }
    }
}

@Composable
private fun EmptyState(message: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Surface), shape = RoundedCornerShape(16.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Border)) {
        Text(message, color = Color(0xFF9A9CA3), fontSize = 12.sp, lineHeight = 19.sp, textAlign = TextAlign.Start, modifier = Modifier.fillMaxWidth().padding(16.dp))
    }
}

@Composable
private fun SummaryBanner(value: String, title: String, subtitle: String) {
    Card(colors = CardDefaults.cardColors(containerColor = SurfaceLight), shape = RoundedCornerShape(20.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Border)) {
        Row(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(value, color = Gold, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.Start, modifier = Modifier.weight(1f)) {
                Text(title, color = Cream, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Start)
                Text(subtitle, color = Color(0xFF85878E), fontSize = 11.sp, textAlign = TextAlign.Start)
            }
        }
    }
}

@Composable
private fun CaseDetailCard(title: String, number: String, court: String, status: String, progress: Float, accent: Color) {
    Card(colors = CardDefaults.cardColors(containerColor = Surface), shape = RoundedCornerShape(20.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Border)) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.Start) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(title, color = Cream, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f), textAlign = TextAlign.Start)
                Text(status, color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.background(accent.copy(alpha = 0.12f), RoundedCornerShape(10.dp)).padding(horizontal = 8.dp, vertical = 5.dp))
            }
            Spacer(Modifier.height(10.dp))
            Text("رقم الملف: $number", color = Color(0xFF9A9CA3), fontSize = 12.sp, textAlign = TextAlign.Start)
            Text(court, color = Color(0xFF777983), fontSize = 11.sp, textAlign = TextAlign.Start)
            Spacer(Modifier.height(14.dp))
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(5.dp), color = accent, trackColor = Color(0xFF34363D))
        }
    }
}

@Composable
private fun CalendarScreen(
    hearings: List<HearingRecord>,
    cases: List<CaseRecord>,
    canManage: Boolean,
    onAddHearing: (String, String, String, String) -> Unit
) {
    var showAdd by remember { mutableStateOf(false) }
    var selectedCaseId by remember(cases) { mutableStateOf(cases.firstOrNull()?.id.orEmpty()) }
    var date by remember { mutableStateOf("") }
    var time by remember { mutableStateOf("09:00") }
    var room by remember { mutableStateOf("") }
    var purpose by remember { mutableStateOf("") }

    PageColumn {
        Header("التقويم القضائي", "الجلسات والمواعيد")
        if (canManage) {
            Button(
                onClick = { showAdd = !showAdd },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Background),
                shape = RoundedCornerShape(14.dp),
                enabled = cases.isNotEmpty()
            ) { Text(if (cases.isEmpty()) "أضف قضية أولًا" else if (showAdd) "إغلاق" else "إضافة جلسة", fontWeight = FontWeight.ExtraBold) }
        }

        if (showAdd && canManage && cases.isNotEmpty()) {
            InputCard {
                Text("القضية", color = Color(0xFF9C9DA4), fontSize = 11.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
                cases.forEach { c ->
                    val selected = c.id == selectedCaseId
                    Text(
                        "${c.title} (${c.caseNumber})",
                        color = if (selected) Background else Cream,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.fillMaxWidth().background(if (selected) Gold else Color(0xFF23252B), RoundedCornerShape(10.dp)).clickable { selectedCaseId = c.id }.padding(10.dp),
                        textAlign = TextAlign.Start
                    )
                }
                AppField(date, { date = it }, "التاريخ (YYYY-MM-DD)")
                AppField(time, { time = it }, "الوقت (HH:MM)")
                AppField(room, { room = it }, "القاعة / المكان")
                AppField(purpose, { purpose = it }, "سبب الجلسة")
                Button(
                    onClick = {
                        val iso = "${date.trim()}T${time.trim()}:00"
                        if (selectedCaseId.isNotBlank() && date.isNotBlank()) {
                            onAddHearing(selectedCaseId, iso, room, purpose)
                            showAdd = false; date = ""; room = ""; purpose = ""
                        }
                    },
                    enabled = selectedCaseId.isNotBlank() && date.isNotBlank() && time.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Background),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("حفظ الجلسة", fontWeight = FontWeight.Bold) }
            }
        }

        SectionTitle("الجلسات")
        if (hearings.isEmpty()) EmptyState("لا توجد جلسات مضافة بعد.")
        hearings.forEachIndexed { index, hearing -> HearingRow(hearing = hearing, accent = if (index % 2 == 0) Gold else Mint) }
    }
}

@Composable
private fun HearingRow(hearing: HearingRecord, accent: Color) {
    val (day, month, time) = splitDate(hearing.scheduledAt)
    Card(colors = CardDefaults.cardColors(containerColor = Surface), shape = RoundedCornerShape(18.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Border)) {
        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(width = 6.dp, height = 56.dp).background(accent, RoundedCornerShape(3.dp)))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                Text(hearing.caseTitle ?: hearing.purpose ?: "جلسة", color = Cream, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Start)
                Text("${hearing.courtroom ?: "—"} · $time", color = Color(0xFF8F9198), fontSize = 11.sp, textAlign = TextAlign.Start)
                Text(hearing.purpose ?: "", color = Color(0xFF777983), fontSize = 10.sp, textAlign = TextAlign.Start)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(day, color = accent, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                Text(month, color = Color(0xFF8F9198), fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun DocumentsScreen(
    documents: List<DocumentRecord>,
    canManage: Boolean,
    onAddDocument: (String, String) -> Unit
) {
    var showAdd by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("other") }

    PageColumn {
        Header("المستندات", "الأرشيف الإلكتروني")
        SummaryBanner(documents.size.twoDigits(), "مستند محفوظ", "حسب السجل الحالي")
        if (canManage) {
            Button(onClick = { showAdd = !showAdd }, modifier = Modifier.fillMaxWidth().height(48.dp), colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Background), shape = RoundedCornerShape(14.dp)) {
                Text(if (showAdd) "إغلاق" else "إضافة مستند", fontWeight = FontWeight.ExtraBold)
            }
        }
        if (showAdd && canManage) {
            InputCard {
                AppField(title, { title = it }, "عنوان المستند")
                StatusChips(listOf("contract" to "عقد", "memo" to "مذكرة", "power_of_attorney" to "توكيل", "judgment" to "حكم", "other" to "أخرى"), category) { category = it }
                Button(onClick = { if (title.isNotBlank()) { onAddDocument(title, category); title = ""; category = "other"; showAdd = false } }, enabled = title.isNotBlank(), modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Background), shape = RoundedCornerShape(12.dp)) {
                    Text("حفظ المستند", fontWeight = FontWeight.Bold)
                }
            }
        }
        if (documents.isEmpty()) EmptyState("لا توجد مستندات مضافة بعد.")
        documents.forEach { document -> DocumentRow(title = document.title, type = fileType(document.mimeType), size = formatSize(document.sizeBytes), date = shortDate(document.createdAt)) }
    }
}

@Composable
private fun DocumentRow(title: String, type: String, size: String, date: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Surface), shape = RoundedCornerShape(16.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Border)) {
        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(type, color = Gold, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.background(Gold.copy(alpha = 0.12f), RoundedCornerShape(8.dp)).padding(horizontal = 7.dp, vertical = 5.dp))
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                Text(title, color = Cream, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Start)
                Text("$size · $date", color = Color(0xFF8F9198), fontSize = 10.sp, textAlign = TextAlign.Start)
            }
        }
    }
}

@Composable
private fun ProfileScreen(
    profile: Profile?,
    invoices: List<InvoiceRecord>,
    bookingMessage: String?,
    onBookConsultation: (String, String, String) -> Unit,
    onAddInvoice: (String, Double, Double, String) -> Unit,
    onSaveProfile: (String, String, String) -> Unit,
    onChangePassword: (String) -> Unit,
    onManageUsers: () -> Unit,
    onSignOut: () -> Unit
) {
    var consultationType by remember { mutableStateOf("حضورية") }
    var consultationSubject by remember { mutableStateOf("") }
    var consultationDetails by remember { mutableStateOf("") }
    var showInvoiceForm by remember { mutableStateOf(false) }
    var invNumber by remember { mutableStateOf("") }
    var invTotal by remember { mutableStateOf("") }
    var invPaid by remember { mutableStateOf("") }
    var invStatus by remember { mutableStateOf("unpaid") }

    var showEdit by remember { mutableStateOf(false) }
    var editName by remember(profile?.fullName) { mutableStateOf(profile?.fullName.orEmpty()) }
    var editUsername by remember(profile?.username) { mutableStateOf(profile?.username.orEmpty()) }
    var editPhone by remember(profile?.phone) { mutableStateOf(profile?.phone.orEmpty()) }
    var newPassword by remember { mutableStateOf("") }
    var localMsg by remember { mutableStateOf<String?>(null) }

    val displayName = profile?.fullName?.takeIf { it.isNotBlank() } ?: profile?.username?.takeIf { it.isNotBlank() } ?: "مستخدم"
    val displayPhone = profile?.phone?.takeIf { it.isNotBlank() } ?: profile?.username?.takeIf { it.isNotBlank() } ?: "—"
    val isAdmin = profile?.role == "admin"
    val total = invoices.sumOf { it.total }
    val paid = invoices.sumOf { it.paid }
    val remaining = (total - paid).coerceAtLeast(0.0)

    PageColumn {
        Header("حسابي", "بيانات المستخدم والاستشارات")
        Card(colors = CardDefaults.cardColors(containerColor = SurfaceLight), shape = RoundedCornerShape(22.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Border)) {
            Row(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(58.dp).background(Gold.copy(alpha = 0.16f), CircleShape), contentAlignment = Alignment.Center) {
                    Text(displayName.firstOrNull()?.toString() ?: "م", color = Gold, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                    Text(displayName, color = Cream, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Start)
                    Text(displayPhone, color = Color(0xFF999BA2), fontSize = 12.sp, textAlign = TextAlign.Start)
                }
            }
        }

        if (isAdmin) {
            Card(modifier = Modifier.fillMaxWidth().clickable(onClick = onManageUsers), colors = CardDefaults.cardColors(containerColor = Color(0xFF221E16)), shape = RoundedCornerShape(18.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Gold.copy(alpha = 0.55f))) {
                Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("⚙", color = Gold, fontSize = 22.sp)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                        Text("إدارة المستخدمين", color = Gold, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                        Text("اعتماد الحسابات الجديدة أو رفضها أو حذفها", color = Color(0xFFB3B4BA), fontSize = 10.sp)
                    }
                    Text("›", color = Gold, fontSize = 24.sp)
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth().clickable { showEdit = !showEdit },
            colors = CardDefaults.cardColors(containerColor = Color(0xFF17191E)),
            shape = RoundedCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Border)
        ) {
            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(if (showEdit) "▾" else "‹", color = Gold, fontSize = 22.sp)
                Spacer(Modifier.weight(1f))
                Text("بياناتي", color = Cream, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }

        if (showEdit) {
            InputCard {
                AppField(editName, { editName = it }, "الاسم")
                AppField(editUsername, { editUsername = it }, "اسم المستخدم")
                AppField(editPhone, { editPhone = it }, "رقم الجوال", keyboardType = KeyboardType.Phone)
                Button(
                    onClick = {
                        onSaveProfile(editName, editUsername, editPhone)
                        localMsg = "تم حفظ البيانات."
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Background),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("حفظ البيانات", fontWeight = FontWeight.Bold) }

                Spacer(Modifier.height(6.dp))
                AppField(newPassword, { newPassword = it }, "كلمة المرور الجديدة", keyboardType = KeyboardType.Password)
                Button(
                    onClick = {
                        if (newPassword.length >= 6) {
                            onChangePassword(newPassword)
                            newPassword = ""
                            localMsg = "تم تحديث كلمة المرور."
                        } else {
                            localMsg = "كلمة المرور يجب أن تكون 6 أحرف على الأقل."
                        }
                    },
                    enabled = newPassword.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2A2C33), contentColor = Gold),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("تغيير كلمة المرور", fontWeight = FontWeight.Bold) }

                if (localMsg != null) {
                    Text(localMsg!!, color = Mint, fontSize = 11.sp, textAlign = TextAlign.Start, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        SectionTitle("الملف المالي")
        Card(colors = CardDefaults.cardColors(containerColor = GoldSoft), shape = RoundedCornerShape(18.dp)) {
            Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                FinanceStat("المتبقي", money(remaining))
                FinanceStat("المدفوع", money(paid))
                FinanceStat("إجمالي الأتعاب", money(total))
            }
        }

        if (isAdmin) {
            Button(onClick = { showInvoiceForm = !showInvoiceForm }, modifier = Modifier.fillMaxWidth().height(46.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2A2C33), contentColor = Gold), shape = RoundedCornerShape(14.dp)) {
                Text(if (showInvoiceForm) "إغلاق" else "إضافة فاتورة", fontWeight = FontWeight.Bold)
            }
            if (showInvoiceForm) {
                InputCard {
                    AppField(invNumber, { invNumber = it }, "رقم الفاتورة")
                    AppField(invTotal, { invTotal = it }, "إجمالي المبلغ", keyboardType = KeyboardType.Number)
                    AppField(invPaid, { invPaid = it }, "المبلغ المدفوع", keyboardType = KeyboardType.Number)
                    StatusChips(listOf("unpaid" to "غير مدفوعة", "partial" to "جزئية", "paid" to "مدفوعة"), invStatus) { invStatus = it }
                    Button(onClick = {
                        val t = invTotal.toDoubleOrNull() ?: 0.0; val p = invPaid.toDoubleOrNull() ?: 0.0
                        if (invNumber.isNotBlank()) { onAddInvoice(invNumber, t, p, invStatus); invNumber = ""; invTotal = ""; invPaid = ""; invStatus = "unpaid"; showInvoiceForm = false }
                    }, enabled = invNumber.isNotBlank(), modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Background), shape = RoundedCornerShape(12.dp)) {
                        Text("حفظ الفاتورة", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (invoices.isEmpty()) {
            EmptyState("لا توجد فواتير بعد.")
        }
        invoices.forEach { inv ->
            Card(colors = CardDefaults.cardColors(containerColor = Surface), shape = RoundedCornerShape(14.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Border)) {
                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                        Text("فاتورة ${inv.invoiceNumber}", color = Cream, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text("الإجمالي ${money(inv.total)} · المدفوع ${money(inv.paid)}", color = Color(0xFF9A9CA3), fontSize = 11.sp)
                    }
                    Text(statusLabel(inv.status), color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        SectionTitle("حجز استشارة")
        Text("اختر نوع الاستشارة", color = Color(0xFFB3B4BA), fontSize = 12.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("حضورية", "مرئية", "مكتوبة").forEach { type ->
                val selected = consultationType == type
                Text(type, color = if (selected) Background else Cream, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f).background(if (selected) Gold else Surface, RoundedCornerShape(12.dp)).border(1.dp, if (selected) Gold else Border, RoundedCornerShape(12.dp)).clickable { consultationType = type }.padding(vertical = 12.dp))
            }
        }
        InputCard {
            AppField(consultationSubject, { consultationSubject = it }, "موضوع الاستشارة")
            AppField(consultationDetails, { consultationDetails = it }, "تفاصيل الاستشارة", singleLine = false)
            Button(onClick = { onBookConsultation(consultationType, consultationSubject.ifBlank { "استشارة $consultationType" }, consultationDetails); consultationSubject = ""; consultationDetails = "" }, modifier = Modifier.fillMaxWidth().height(52.dp), colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Background), shape = RoundedCornerShape(14.dp)) {
                Text("إرسال طلب الاستشارة", fontWeight = FontWeight.ExtraBold)
            }
        }
        if (bookingMessage != null) {
            Text(bookingMessage, color = if (bookingMessage.contains("تم")) Mint else Color(0xFFE0B15A), fontSize = 11.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
        }

        OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth().height(48.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFF8A80)), shape = RoundedCornerShape(14.dp)) {
            Text("تسجيل الخروج", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun InputCard(content: @Composable ColumnScope.() -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = SurfaceLight), shape = RoundedCornerShape(18.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Border)) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

@Composable
private fun AppField(value: String, onValueChange: (String) -> Unit, label: String, keyboardType: KeyboardType = KeyboardType.Text, singleLine: Boolean = true) {
    OutlinedTextField(
        value = value, onValueChange = onValueChange, label = { Text(label) }, singleLine = singleLine, minLines = if (singleLine) 1 else 3,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType), modifier = Modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Cream, unfocusedTextColor = Cream, focusedBorderColor = Gold, unfocusedBorderColor = Border, focusedLabelColor = Gold, unfocusedLabelColor = Color(0xFF9C9DA4), cursorColor = Gold)
    )
}

@Composable
private fun StatusChips(options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            Text(label, color = if (isSelected) Background else Cream, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f).background(if (isSelected) Gold else Color(0xFF23252B), RoundedCornerShape(10.dp)).clickable { onSelect(value) }.padding(vertical = 10.dp))
        }
    }
}

@Composable
private fun FinanceStat(title: String, amount: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(amount, color = Background, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
        Text(title, color = Color(0xFF655331), fontSize = 10.sp)
    }
}

@Composable
private fun AdminUsersScreen(
    repository: LawRepository,
    onBack: () -> Unit
) {
    var users by remember { mutableStateOf<List<Profile>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var busyId by remember { mutableStateOf<String?>(null) }
    var deleteTarget by remember { mutableStateOf<Profile?>(null) }
    var reloadKey by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()

    suspend fun reload() {
        loading = true
        runCatching { repository.listUsers() }
            .onSuccess {
                users = it
                error = null
            }
            .onFailure { error = friendlyAdminError(it) }
        loading = false
    }

    fun decide(user: Profile, status: String) {
        if (busyId != null) return
        scope.launch {
            busyId = user.id
            message = null
            runCatching { repository.setUserStatus(user.id, status) }
                .onSuccess {
                    message = if (status == "approved") {
                        "تم اعتماد المستخدم بنجاح."
                    } else {
                        "تم رفض المستخدم."
                    }
                }
                .onFailure { message = friendlyAdminError(it) }
            busyId = null
            reload()
        }
    }

    LaunchedEffect(reloadKey) { reload() }

    ScreenFrame {
        PageColumn {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "‹",
                    color = Gold,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier
                        .clickable(onClick = onBack)
                        .padding(horizontal = 8.dp)
                )
                Spacer(Modifier.weight(1f))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        "إدارة المستخدمين",
                        color = Cream,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "اعتماد الحسابات أو رفضها أو حذفها",
                        color = Color(0xFF9C9DA4),
                        fontSize = 11.sp
                    )
                }
                Spacer(Modifier.width(10.dp))
                Image(
                    painter = painterResource(R.drawable.logo),
                    contentDescription = "شعار المكتب",
                    modifier = Modifier.size(48.dp)
                )
            }

            if (loading) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 30.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Gold)
                }
            }

            if (error != null) {
                Text(
                    error!!,
                    color = Color(0xFFFF8A80),
                    fontSize = 12.sp,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.End
                )
            }
            if (message != null) {
                Text(
                    message!!,
                    color = Mint,
                    fontSize = 12.sp,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.End
                )
            }

            if (!loading && users.isEmpty()) {
                Text(
                    "لا يوجد مستخدمون لعرضهم.",
                    color = Color(0xFF9C9DA4),
                    fontSize = 12.sp,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            }

            users.forEach { user ->
                AdminUserCard(
                    user = user,
                    busy = busyId == user.id,
                    onApprove = { decide(user, "approved") },
                    onReject = { decide(user, "rejected") },
                    onDelete = { deleteTarget = user }
                )
            }

            OutlinedButton(
                onClick = {
                    message = null
                    reloadKey++
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Gold),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("تحديث القائمة", fontWeight = FontWeight.Bold)
            }
        }
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { if (busyId == null) deleteTarget = null },
            title = {
                Text("حذف المستخدم", fontWeight = FontWeight.ExtraBold)
            },
            text = {
                Text(
                    "سيتم حذف حساب «${target.username ?: target.fullName.ifBlank { "مستخدم" }}» نهائيًا. لا يمكن التراجع عن هذه العملية."
                )
            },
            confirmButton = {
                TextButton(
                    enabled = busyId == null,
                    onClick = {
                        scope.launch {
                            busyId = target.id
                            message = null
                            runCatching { repository.deleteUser(target.id) }
                                .onSuccess { message = "تم حذف المستخدم." }
                                .onFailure { message = friendlyAdminError(it) }
                            busyId = null
                            deleteTarget = null
                            reload()
                        }
                    }
                ) {
                    Text("حذف", color = Color(0xFFFF8A80), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { deleteTarget = null },
                    enabled = busyId == null
                ) {
                    Text("إلغاء", color = Color(0xFF9C9DA4))
                }
            }
        )
    }
}

@Composable
private fun AdminUserCard(
    user: Profile,
    busy: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    onDelete: () -> Unit
) {
    val isAdmin = user.role == "admin"
    val statusColor = when (user.status) {
        "approved" -> Mint
        "rejected" -> Color(0xFFFF8A80)
        else -> Gold
    }
    val statusText = when (user.status) {
        "approved" -> "معتمد"
        "rejected" -> "مرفوض"
        else -> "بانتظار الاعتماد"
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceLight),
        shape = RoundedCornerShape(18.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Border)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    statusText,
                    color = statusColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier
                        .background(statusColor.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                )
                Spacer(Modifier.weight(1f))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        user.username?.takeIf { it.isNotBlank() }
                            ?: user.fullName.ifBlank { "مستخدم" },
                        color = Cream,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    val subtitle = listOfNotNull(
                        user.phone?.takeIf { it.isNotBlank() },
                        roleLabel(user.role)
                    ).joinToString(" · ")
                    Text(subtitle, color = Color(0xFF9C9DA4), fontSize = 11.sp)
                }
            }

            if (isAdmin) {
                Text(
                    "حساب مسؤول النظام — لا يمكن تعديله من هنا.",
                    color = Color(0xFF85878E),
                    fontSize = 10.sp,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.End
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminAction(
                        text = if (busy) "..." else "اعتماد",
                        color = Mint,
                        enabled = !busy && user.status != "approved",
                        modifier = Modifier.weight(1f),
                        onClick = onApprove
                    )
                    AdminAction(
                        text = "رفض",
                        color = Color(0xFFE0B15A),
                        enabled = !busy && user.status != "rejected",
                        modifier = Modifier.weight(1f),
                        onClick = onReject
                    )
                    AdminAction(
                        text = "حذف",
                        color = Color(0xFFFF8A80),
                        enabled = !busy,
                        modifier = Modifier.weight(1f),
                        onClick = onDelete
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminAction(
    text: String,
    color: Color,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Text(
        text,
        color = if (enabled) color else Color(0xFF6A6C74),
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        modifier = modifier
            .background(
                color.copy(alpha = if (enabled) 0.14f else 0.05f),
                RoundedCornerShape(12.dp)
            )
            .border(
                1.dp,
                color.copy(alpha = if (enabled) 0.5f else 0.15f),
                RoundedCornerShape(12.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 11.dp)
    )
}

private fun roleLabel(role: String): String = when (role) {
    "admin" -> "مسؤول النظام"
    "lawyer", "assistant" -> "فريق المكتب"
    else -> "موكل"
}

private fun friendlyAdminError(error: Throwable): String {
    val message = error.message.orEmpty()
    return when {
        message.contains("NOT_ADMIN") -> "هذه العملية متاحة لمسؤول النظام فقط."
        message.contains("CANNOT_MODIFY_SELF") -> "لا يمكنك تعديل حسابك الخاص."
        message.contains("CANNOT_DELETE_SELF") -> "لا يمكنك حذف حسابك الخاص."
        message.contains("CANNOT_DELETE_ADMIN") -> "لا يمكن حذف حساب مسؤول النظام."
        message.contains("USER_HAS_RECORDS") ->
            "لا يمكن حذف المستخدم لوجود قضايا أو مستندات أو فواتير مرتبطة به."
        message.contains("USER_NOT_FOUND") -> "المستخدم غير موجود."
        message.contains("INVALID_STATUS") -> "حالة غير صالحة."
        else -> message.ifBlank { "تعذر تنفيذ العملية." }
    }
}

private fun firstName(profile: Profile?): String =
    profile?.fullName?.trim()?.split(" ")?.firstOrNull()?.ifBlank { null }
        ?: profile?.username?.takeIf { it.isNotBlank() }
        ?: "مستخدم"

private fun consultationMode(type: String): String = when (type) {
    "حضورية" -> "in_person"
    "مرئية" -> "video"
    else -> "written"
}

private fun statusLabel(status: String): String = when (status) {
    "active" -> "قيد المتابعة"
    "pending" -> "قيد الانتظار"
    "on_hold" -> "موقوفة"
    "closed" -> "مغلقة"
    "appealed" -> "استئناف"
    "archived" -> "مؤرشفة"
    "unpaid" -> "غير مدفوعة"
    "partial" -> "مدفوعة جزئيًا"
    "paid" -> "مدفوعة"
    "overdue" -> "متأخرة"
    "cancelled" -> "ملغاة"
    "scheduled" -> "مجدولة"
    "completed" -> "مكتملة"
    "requested" -> "مطلوبة"
    "confirmed" -> "مؤكدة"
    else -> status
}

private fun Int.twoDigits(): String = toString().padStart(2, '0')

private fun splitDate(iso: String): Triple<String, String, String> {
    val parts = iso.take(10).split("-")
    val day = parts.getOrNull(2)?.toIntOrNull()?.toString() ?: "—"
    val month = monthName(parts.getOrNull(1)?.toIntOrNull() ?: 0)
    val time = if (iso.contains("T")) {
        iso.substringAfter('T').take(5).ifBlank { "—" }
    } else {
        "—"
    }
    return Triple(day, month, time)
}

private fun monthName(month: Int): String = listOf(
    "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
    "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
).getOrElse(month - 1) { "" }

private fun shortDate(iso: String): String = iso.take(10)

private fun fileType(mimeType: String?): String =
    mimeType?.substringAfterLast('/')?.uppercase(Locale.US) ?: "FILE"

private fun formatSize(bytes: Long): String = when {
    bytes <= 0 -> "—"
    bytes >= 1_048_576 -> String.format(Locale.US, "%.1f MB", bytes / 1_048_576.0)
    bytes >= 1024 -> String.format(Locale.US, "%d KB", bytes / 1024)
    else -> "$bytes B"
}

private fun money(value: Double): String =
    java.text.NumberFormat.getNumberInstance(Locale.US).apply {
        maximumFractionDigits = 0
    }.format(value)

