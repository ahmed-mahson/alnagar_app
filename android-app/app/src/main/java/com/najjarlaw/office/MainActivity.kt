package com.najjarlaw.office

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import android.provider.DocumentsContract
import android.telephony.SmsManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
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
import androidx.core.content.FileProvider
import com.najjarlaw.office.data.ArchiveRecord
import com.najjarlaw.office.data.CaseRecord
import com.najjarlaw.office.data.ConsultationRecord
import com.najjarlaw.office.data.DocumentRecord
import com.najjarlaw.office.data.HearingRecord
import com.najjarlaw.office.data.InvoiceRecord
import com.najjarlaw.office.data.LawRepository
import com.najjarlaw.office.data.PickedFile
import com.najjarlaw.office.data.PortalData
import com.najjarlaw.office.data.Profile
import com.najjarlaw.office.data.SupabaseClient
import com.najjarlaw.office.data.SupabaseSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.util.Locale

private val Gold = Color(0xFFD9A441)
private val GoldSoft = Color(0xFFE7C477)
private val Background = Color(0xFF101216)
private val Surface = Color(0xFF191B20)
private val SurfaceLight = Color(0xFF1B1D23)
private val Border = Color(0xFF2D3038)
private val Cream = Color(0xFFF5F0E6)
private val Mint = Color(0xFF79B9A4)
private val Danger = Color(0xFFFF8A80)
private val Muted = Color(0xFF9C9DA4)

private const val OFFICE_NAME = "المحامي د.عبدالناصر النجار"
private const val OFFICE_NAME_EN = "Lawyer Dr. Abdulnasser Al-Najjar"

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
        setContent { NajjarLawRoot() }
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
                AuthScreen(client = client, onAuthenticated = { session = it })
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

    Box(modifier = Modifier.fillMaxSize().background(Background), contentAlignment = Alignment.Center) {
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
                .padding(horizontal = 28.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(R.drawable.logo),
                contentDescription = "شعار المكتب",
                modifier = Modifier.size(104.dp)
            )
            Spacer(Modifier.height(10.dp))
            Text(
                OFFICE_NAME,
                color = Cream,
                fontSize = 21.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
            Text(
                OFFICE_NAME_EN,
                color = Gold,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(26.dp))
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
                AuthField(username, { username = it }, "اسم المستخدم", KeyboardType.Text)
                Spacer(Modifier.height(10.dp))
                AuthField(phone, { phone = it }, "رقم الجوال", KeyboardType.Phone)
            } else {
                AuthField(identifier, { identifier = it }, "رقم الجوال أو اسم المستخدم", KeyboardType.Text)
            }
            Spacer(Modifier.height(10.dp))
            AuthField(password, { password = it }, "كلمة المرور", KeyboardType.Password, isPassword = true)

            if (!isSignUp) {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { rememberLogin = !rememberLogin },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = rememberLogin,
                        onCheckedChange = { rememberLogin = it },
                        colors = CheckboxDefaults.colors(checkedColor = Gold, uncheckedColor = Muted, checkmarkColor = Background)
                    )
                    Text("حفظ تسجيل الدخول", color = Color(0xFFD9D5CB), fontSize = 12.sp)
                }
            }

            error?.let {
                Spacer(Modifier.height(10.dp))
                Text(it, color = Danger, fontSize = 12.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
            }
            notice?.let {
                Spacer(Modifier.height(10.dp))
                Text(it, color = Mint, fontSize = 12.sp, lineHeight = 18.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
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
                                identifier = phone.trim()
                                password = ""
                                isSignUp = false
                                notice = "تم إنشاء الحساب. حسابك الآن بانتظار اعتماد مدير النظام، وبعدها يمكنك تسجيل الدخول برقم الجوال أو اسم المستخدم."
                            } else {
                                val newSession = client.signIn(identifier.trim(), password)
                                if (!rememberLogin) client.clearSavedSession(keepInMemory = true)
                                onAuthenticated(newSession)
                            }
                        } catch (e: Exception) {
                            error = friendlyError(e)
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
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Background, strokeWidth = 2.dp)
                } else {
                    Text(if (isSignUp) "إنشاء الحساب" else "دخول", fontWeight = FontWeight.ExtraBold)
                }
            }
            TextButton(onClick = { isSignUp = !isSignUp; error = null; notice = null }) {
                Text(if (isSignUp) "لدي حساب بالفعل" else "إنشاء حساب جديد", color = Gold, fontSize = 12.sp)
            }
            Text(
                if (isSignUp) "لا حاجة للبريد الإلكتروني — اسم المستخدم ورقم الجوال فقط." else "أدخل رقم الجوال أو اسم المستخدم وكلمة المرور.",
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
    var profile by remember(session.userId) { mutableStateOf<Profile?>(null) }
    var error by remember(session.userId) { mutableStateOf<String?>(null) }
    var reloadKey by remember(session.userId) { mutableStateOf(0) }

    LaunchedEffect(session.userId, reloadKey) {
        state = AccountState.Loading
        error = null
        runCatching { repository.loadProfile() }
            .onSuccess {
                profile = it
                state = when (it?.status) {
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
        AccountState.Loading -> Box(Modifier.fillMaxSize().background(Background), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Gold)
        }
        AccountState.Approved -> NajjarLawApp(repository = repository, initialProfile = profile, onSignOut = onSignOut)
        AccountState.Pending -> AccountStatusScreen(
            title = "حسابك قيد المراجعة",
            message = "تم إنشاء حسابك بنجاح، وهو الآن بانتظار اعتماد مدير النظام. يمكنك الدخول إلى البوابة مباشرة بعد الموافقة.",
            symbol = "⏳",
            accent = Gold,
            onSignOut = onSignOut,
            onRetry = { reloadKey++ }
        )
        AccountState.Rejected -> AccountStatusScreen(
            title = "تم رفض الحساب",
            message = "لم يتم اعتماد حسابك من مدير النظام. يرجى التواصل مع مكتب المحامي للاستفسار.",
            symbol = "✕",
            accent = Danger,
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
    Box(Modifier.fillMaxSize().background(Background), contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(R.drawable.logo),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(340.dp).alpha(0.04f)
        )
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 30.dp, vertical = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(84.dp).background(accent.copy(alpha = 0.14f), CircleShape).border(1.dp, accent.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) { Text(symbol, color = accent, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold) }
            Spacer(Modifier.height(20.dp))
            Text(title, color = Cream, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(10.dp))
            Text(message, color = Color(0xFFA8A9AF), fontSize = 13.sp, lineHeight = 21.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(26.dp))
            if (onRetry != null) {
                PrimaryButton("تحديث الحالة", onClick = onRetry)
                Spacer(Modifier.height(10.dp))
            }
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Danger),
                shape = RoundedCornerShape(14.dp)
            ) { Text("تسجيل الخروج", fontWeight = FontWeight.Bold) }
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
            focusedTextColor = Cream, unfocusedTextColor = Cream,
            focusedBorderColor = Gold, unfocusedBorderColor = Border,
            focusedLabelColor = Gold, unfocusedLabelColor = Muted, cursorColor = Gold
        )
    )
}

private enum class Tab(val title: String, val icon: ImageVector) {
    Home("الرئيسية", Icons.Filled.Home),
    Cases("القضايا", Icons.Filled.AccountBalance),
    Clients("الموكلون", Icons.Filled.People),
    Documents("المستندات", Icons.Filled.Description),
    More("المزيد", Icons.Filled.MoreHoriz),
    Sessions("الجلسات", Icons.Filled.CalendarMonth),
    Profile("حسابي", Icons.Filled.Person)
}

@Composable
private fun NajjarLawApp(
    repository: LawRepository,
    initialProfile: Profile?,
    onSignOut: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var selected by remember { mutableStateOf(Tab.Home) }
    var data by remember { mutableStateOf(PortalData.Empty) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }
    var isAdmin by remember { mutableStateOf(initialProfile?.role == "admin") }
    var subScreen by remember { mutableStateOf<String?>(null) }
    val isWide = LocalConfiguration.current.screenWidthDp >= 600

    suspend fun refresh() {
        loading = true
        runCatching { repository.loadPortal() }
            .onSuccess {
                data = it
                isAdmin = it.profile?.role == "admin"
                error = null
            }
            .onFailure { error = friendlyError(it) }
        loading = false
    }

    fun refreshNow() { scope.launch { refresh() } }
    fun showNotice(text: String) { notice = text }

    LaunchedEffect(Unit) { refresh() }

    val tabs = if (isAdmin) {
        listOf(Tab.Home, Tab.Cases, Tab.Clients, Tab.Documents, Tab.More)
    } else {
        listOf(Tab.Home, Tab.Sessions, Tab.Documents, Tab.Profile)
    }
    LaunchedEffect(isAdmin) { if (selected !in tabs) selected = Tab.Home }
    LaunchedEffect(notice) {
        if (notice != null) {
            kotlinx.coroutines.delay(3500)
            notice = null
        }
    }

    Scaffold(
        containerColor = Background,
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF15171B), tonalElevation = 10.dp) {
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = selected == tab && subScreen == null,
                        onClick = { selected = tab; subScreen = null },
                        icon = { Icon(tab.icon, contentDescription = tab.title) },
                        label = { Text(tab.title, fontSize = if (isWide) 12.sp else 10.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Gold, selectedTextColor = Gold,
                            indicatorColor = Color(0x332D3038),
                            unselectedIconColor = Color(0xFF96989F), unselectedTextColor = Color(0xFF96989F)
                        )
                    )
                }
            }
        }
    ) { padding ->
        ScreenFrame(Modifier.padding(padding)) {
            Column(Modifier.fillMaxSize()) {
                if (notice != null) {
                    Text(
                        notice!!,
                        color = Background,
                        fontSize = 12.sp,
                        modifier = Modifier.fillMaxWidth().background(Mint).padding(horizontal = 16.dp, vertical = 8.dp),
                        textAlign = TextAlign.Start
                    )
                }
                if (error != null) {
                    Text(
                        error!!.take(220),
                        color = Color(0xFFE0B15A),
                        fontSize = 11.sp,
                        modifier = Modifier.fillMaxWidth().background(Color(0xFF1B1710)).padding(horizontal = 16.dp, vertical = 8.dp),
                        textAlign = TextAlign.Start
                    )
                }
                Box(Modifier.fillMaxSize()) {
                    val sub = subScreen
                    if (sub != null) {
                        when {
                            sub == "calendar" -> CalendarScreen(
                                repository = repository, data = data, loading = loading,
                                onRefresh = ::refreshNow, onMessage = ::showNotice, onBack = { subScreen = null }
                            )
                            sub == "consultations" -> ConsultationsScreen(
                                repository = repository, data = data,
                                onRefresh = ::refreshNow, onMessage = ::showNotice, onBack = { subScreen = null }
                            )
                            sub == "finance" -> FinanceScreen(
                                repository = repository, data = data,
                                onRefresh = ::refreshNow, onMessage = ::showNotice, onBack = { subScreen = null }
                            )
                            sub == "archive" -> ArchiveScreen(
                                repository = repository,
                                onRefresh = ::refreshNow, onMessage = ::showNotice, onBack = { subScreen = null }
                            )
                            sub == "users" -> AdminUsersScreen(
                                repository = repository, onBack = { subScreen = null }
                            )
                            sub == "settings" -> AdminSettingsScreen(
                                repository = repository, data = data,
                                onRefresh = ::refreshNow, onMessage = ::showNotice, onBack = { subScreen = null }
                            )
                            sub == "about" -> AboutScreen(onBack = { subScreen = null })
                            sub == "mycases" -> CasesScreen(
                                repository = repository, data = data, isAdmin = false, loading = loading,
                                onRefresh = ::refreshNow, onMessage = ::showNotice,
                                onOpenCase = { subScreen = "case:${it.id}" }
                            )
                            sub.startsWith("case:") -> CaseDetailScreen(
                                repository = repository, data = data, caseId = sub.removePrefix("case:"),
                                isAdmin = isAdmin, onRefresh = ::refreshNow, onMessage = ::showNotice,
                                onBack = { subScreen = null }, onOpenSub = { subScreen = it }
                            )
                            sub.startsWith("client:") -> ClientDetailScreen(
                                repository = repository, data = data, clientId = sub.removePrefix("client:"),
                                onRefresh = ::refreshNow, onMessage = ::showNotice,
                                onBack = { subScreen = null }
                            )
                            else -> { subScreen = null }
                        }
                    } else {
                        when (selected) {
                            Tab.Home -> HomeScreen(
                                data = data, isAdmin = isAdmin, loading = loading,
                                onNavigate = { selected = it },
                                onOpenSub = { subScreen = it },
                                onOpenCase = { subScreen = "case:${it.id}" }
                            )
                            Tab.Cases -> CasesScreen(
                                repository = repository, data = data, isAdmin = isAdmin, loading = loading,
                                onRefresh = ::refreshNow, onMessage = ::showNotice,
                                onOpenCase = { subScreen = "case:${it.id}" }
                            )
                            Tab.Clients -> ClientsScreen(
                                repository = repository, data = data,
                                onRefresh = ::refreshNow, onMessage = ::showNotice,
                                onOpenClient = { subScreen = "client:${it.id}" }
                            )
                            Tab.Documents -> DocumentsScreen(
                                repository = repository, data = data, isAdmin = isAdmin,
                                onRefresh = ::refreshNow, onMessage = ::showNotice
                            )
                            Tab.Sessions -> SessionsScreen(data = data, isAdmin = false)
                            Tab.Profile -> ClientProfileScreen(
                                repository = repository, data = data,
                                onRefresh = ::refreshNow, onMessage = ::showNotice,
                                onSignOut = onSignOut
                            )
                            Tab.More -> MoreScreen(
                                data = data, onOpenSub = { subScreen = it },
                                onOpenUsers = { subScreen = "users" },
                                onOpenSettings = { subScreen = "settings" },
                                onSignOut = onSignOut
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScreenFrame(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.fillMaxSize().background(Background)) {
        Image(
            painter = painterResource(R.drawable.logo),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(300.dp).align(Alignment.Center).alpha(0.045f)
        )
        content()
    }
}

@Composable
private fun PageColumn(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = content
    )
}

@Composable
private fun BrandHeader(subtitle: String? = null) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Image(painter = painterResource(R.drawable.logo), contentDescription = "شعار المكتب", modifier = Modifier.size(52.dp))
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
            if (subtitle != null) {
                Text(subtitle, color = Muted, fontSize = 11.sp, textAlign = TextAlign.Start)
            }
            Text(OFFICE_NAME, color = Cream, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Start)
            Text(OFFICE_NAME_EN, color = Gold, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Start)
        }
    }
}

@Composable
private fun Header(title: String, subtitle: String? = null, onBack: (() -> Unit)? = null) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "رجوع", tint = Gold) }
        } else {
            Image(painter = painterResource(R.drawable.logo), contentDescription = "شعار المكتب", modifier = Modifier.size(46.dp))
            Spacer(Modifier.width(10.dp))
        }
        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
            Text(title, color = Cream, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Start)
            if (subtitle != null) Text(subtitle, color = Muted, fontSize = 11.sp, textAlign = TextAlign.Start)
        }
    }
}

@Composable
private fun SectionTitle(title: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = Cream, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f), textAlign = TextAlign.Start)
        if (action != null) {
            Text(action, color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { onAction?.invoke() })
        }
    }
}

@Composable
private fun HomeScreen(
    data: PortalData,
    isAdmin: Boolean,
    loading: Boolean,
    onNavigate: (Tab) -> Unit,
    onOpenSub: (String) -> Unit,
    onOpenCase: (CaseRecord) -> Unit
) {
    val cases = data.cases
    val hearings = data.hearings
    val documents = data.documents
    val activeCases = cases.count { it.status != "closed" && it.status != "archived" }
    val upcoming = hearings.count { it.status == "scheduled" }
    val nextHearing = hearings.firstOrNull { it.status == "scheduled" } ?: hearings.firstOrNull()

    PageColumn {
        BrandHeader(if (isAdmin) "لوحة مدير النظام" else "بوابة الموكل")

        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceLight),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, Border)
        ) {
            Row(modifier = Modifier.padding(18.dp).heightIn(min = 120.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(painter = painterResource(R.drawable.logo), contentDescription = null, modifier = Modifier.size(96.dp).alpha(0.95f))
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                    Text("مرحبًا، ${firstName(data.profile)}", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Start)
                    Text(
                        if (isAdmin) "إدارة المكتب\nفي مكان واحد" else "ملفك القانوني\nفي مكان واحد",
                        color = Color(0xFFFCF8F0), fontSize = 24.sp, lineHeight = 31.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Start
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (isAdmin) "القضايا والموكلون والجلسات والملفات والمالية." else "تابع جلساتك وملفاتك مع مدير النظام.",
                        color = Color(0xFFA8A9AF), fontSize = 11.sp, lineHeight = 18.sp, textAlign = TextAlign.Start
                    )
                }
            }
        }

        if (!loading) {
            SectionTitle("نظرة سريعة")
            Row(
                modifier = Modifier.fillMaxWidth().background(Surface, RoundedCornerShape(18.dp)).border(1.dp, Border, RoundedCornerShape(18.dp)).padding(vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Stat(activeCases.twoDigits(), "قضايا نشطة")
                Stat(upcoming.twoDigits(), "جلسة قادمة")
                if (isAdmin) {
                    Stat(data.clients.size.twoDigits(), "موكل")
                } else {
                    Stat(documents.size.twoDigits(), "ملف")
                }
            }
        }

        SectionTitle(if (isAdmin) "إجراء قضائي سريع" else "الإجراءات السريعة")
        if (isAdmin) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                QuickAction("قضية جديدة", "⚖", Modifier.weight(1f)) { onNavigate(Tab.Cases) }
                QuickAction("موكل جديد", "👤", Modifier.weight(1f)) { onNavigate(Tab.Clients) }
                QuickAction("جلسة", "🗓", Modifier.weight(1f)) { onOpenSub("calendar") }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                QuickAction("مستند", "▤", Modifier.weight(1f)) { onNavigate(Tab.Documents) }
                QuickAction("فاتورة/دفعة", "﷼", Modifier.weight(1f)) { onOpenSub("finance") }
                QuickAction("استشارة", "✉", Modifier.weight(1f)) { onOpenSub("consultations") }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                QuickAction("الأرشيف", "🗄", Modifier.weight(1f)) { onOpenSub("archive") }
                QuickAction("إدارة المستخدمين", "⚙", Modifier.weight(1f)) { onOpenSub("users") }
                QuickAction("الإعدادات", "🔧", Modifier.weight(1f)) { onOpenSub("settings") }
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                QuickAction("قضاياي", "⚖", Modifier.weight(1f)) { onOpenSub("mycases") }
                QuickAction("جلساتي", "🗓", Modifier.weight(1f)) { onNavigate(Tab.Sessions) }
                QuickAction("ملفاتي", "▤", Modifier.weight(1f)) { onNavigate(Tab.Documents) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                QuickAction("إعداداتي", "👤", Modifier.weight(1f)) { onNavigate(Tab.Profile) }
                QuickAction("الاستشارات", "✉", Modifier.weight(1f)) { onOpenSub("consultations") }
                QuickAction("الإشعارات", "🔔", Modifier.weight(1f)) { onNavigate(Tab.Profile) }
            }
        }

        SectionTitle("أقرب جلسة", "عرض الجلسات") { onNavigate(if (isAdmin) Tab.Home else Tab.Sessions) }
        if (nextHearing == null) EmptyState("لا توجد جلسات مجدولة بعد.") else NextHearingCard(nextHearing) { }

        SectionTitle(if (isAdmin) "أحدث القضايا" else "قضاياي", "عرض الكل") { onNavigate(Tab.Cases) }
        if (cases.isEmpty()) {
            EmptyState("لا توجد قضايا مضافة بعد.")
        } else {
            cases.take(3).forEach { case ->
                CaseRow(case) { onOpenCase(case) }
            }
        }

        if (isAdmin && data.clients.isNotEmpty()) {
            SectionTitle("أحدث الموكلين", "عرض الكل") { onNavigate(Tab.Clients) }
            data.clients.take(3).forEach { ClientRow(it) { onNavigate(Tab.Clients) } }
        }
    }
}

@Composable
private fun MoreScreen(
    data: PortalData,
    onOpenSub: (String) -> Unit,
    onOpenUsers: () -> Unit,
    onOpenSettings: () -> Unit,
    onSignOut: () -> Unit
) {
    PageColumn {
        BrandHeader("المزيد والإعدادات")
        MenuCard("الجلسات والتقويم", "متابعة الجلسات والقرارات", "🗓") { onOpenSub("calendar") }
        MenuCard("الاستشارات", "طلبات الاستشارة الواردة", "✉") { onOpenSub("consultations") }
        MenuCard("الملف المالي", "الفواتير والمدفوعات", "﷼") { onOpenSub("finance") }
        MenuCard("الأرشيف", "السجلات المؤرشفة والاستعادة", "🗄") { onOpenSub("archive") }
        MenuCard("إدارة المستخدمين", "اعتماد الحسابات أو رفضها أو حذفها", "⚙", onOpenUsers)
        MenuCard("الإعدادات", "بيانات المكتب والنسخ الاحتياطي", "🔧", onOpenSettings)
        MenuCard("عن التطبيق", "مكتب المحامي د.عبدالناصر النجار", "ⓘ") { onOpenSub("about") }
        Spacer(Modifier.height(6.dp))
        OutlinedButton(
            onClick = onSignOut,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Danger),
            shape = RoundedCornerShape(14.dp)
        ) { Text("تسجيل الخروج", fontWeight = FontWeight.Bold) }
    }
}

@Composable
private fun AboutScreen(onBack: () -> Unit) {
    PageColumn {
        Header("عن التطبيق", "مكتب المحامي د.عبدالناصر النجار", onBack)
        Card(colors = CardDefaults.cardColors(containerColor = SurfaceLight), shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, Border)) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(OFFICE_NAME, color = Gold, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Start)
                Text(OFFICE_NAME_EN, color = Cream, fontSize = 12.sp, textAlign = TextAlign.Start)
                Text("بوابة إدارة المكتب والمحاماة: القضايا، الموكلون، الجلسات والقرارات، المستندات والأرشيف، الاستشارات، والملف المالي.", color = Muted, fontSize = 12.sp, lineHeight = 20.sp, textAlign = TextAlign.Start)
                Text("الإصدار 1.3", color = Gold, fontSize = 11.sp, textAlign = TextAlign.Start)
            }
        }
    }
}

// ============================================================
//  Shared UI building blocks
// ============================================================
@Composable
private fun PrimaryButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().height(48.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Background),
        shape = RoundedCornerShape(13.dp)
    ) { Text(text, fontWeight = FontWeight.ExtraBold) }
}

@Composable
private fun SecondaryButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().height(46.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Gold),
        shape = RoundedCornerShape(13.dp)
    ) { Text(text, fontWeight = FontWeight.Bold) }
}

@Composable
private fun InputCard(content: @Composable ColumnScope.() -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = SurfaceLight), shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, Border)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

@Composable
private fun AppField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true
) {
    OutlinedTextField(
        value = value, onValueChange = onValueChange, label = { Text(label) },
        singleLine = singleLine, minLines = if (singleLine) 1 else 3,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = Modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Cream, unfocusedTextColor = Cream,
            focusedBorderColor = Gold, unfocusedBorderColor = Border,
            focusedLabelColor = Gold, unfocusedLabelColor = Muted, cursorColor = Gold
        )
    )
}

@Composable
private fun SearchField(value: String, onValueChange: (String) -> Unit, placeholder: String = "بحث...") {
    OutlinedTextField(
        value = value, onValueChange = onValueChange, placeholder = { Text(placeholder, fontSize = 12.sp) },
        singleLine = true, modifier = Modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Cream, unfocusedTextColor = Cream,
            focusedBorderColor = Gold, unfocusedBorderColor = Border, cursorColor = Gold
        )
    )
}

@Composable
private fun StatusChips(options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            Text(
                label,
                color = if (isSelected) Background else Cream,
                fontSize = 10.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
                    .background(if (isSelected) Gold else Color(0xFF23252B), RoundedCornerShape(9.dp))
                    .clickable { onSelect(value) }
                    .padding(vertical = 9.dp, horizontal = 2.dp)
            )
        }
    }
}

@Composable
private fun FilterChips(options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            Text(
                label,
                color = if (isSelected) Background else Muted,
                fontSize = 10.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
                    .background(if (isSelected) Gold else Surface, RoundedCornerShape(9.dp))
                    .border(1.dp, if (isSelected) Gold else Border, RoundedCornerShape(9.dp))
                    .clickable { onSelect(value) }
                    .padding(vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun ChoiceField(label: String, options: List<Pair<String, String>>, selectedId: String, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = options.firstOrNull { it.first == selectedId }?.second ?: "اختر"
    Column(Modifier.fillMaxWidth()) {
        Text(label, color = Muted, fontSize = 11.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
        Spacer(Modifier.height(4.dp))
        Box(Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { expanded = true },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Cream),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(selectedLabel, modifier = Modifier.weight(1f), textAlign = TextAlign.Start, fontSize = 12.sp)
                Text("▾", color = Gold)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, modifier = Modifier.background(SurfaceLight)) {
                options.forEach { (id, name) ->
                    DropdownMenuItem(text = { Text(name, color = Cream, fontSize = 12.sp) }, onClick = { onSelect(id); expanded = false })
                }
            }
        }
    }
}

@Composable
private fun EmptyState(message: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Surface), shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, Border)) {
        Text(message, color = Color(0xFF9A9CA3), fontSize = 12.sp, lineHeight = 19.sp, textAlign = TextAlign.Start, modifier = Modifier.fillMaxWidth().padding(16.dp))
    }
}

@Composable
private fun Stat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(86.dp)) {
        Text(value, color = Gold, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
        Text(label, color = Color(0xFF95969D), fontSize = 10.sp)
    }
}

@Composable
private fun QuickAction(label: String, icon: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(
        modifier = modifier.height(86.dp).clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1C22)),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color(0xFF2B2D34))
    ) {
        Column(Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.SpaceBetween, horizontalAlignment = Alignment.Start) {
            Text(icon, color = Gold, fontSize = 21.sp)
            Text(label, color = Color(0xFFEAE6DD), fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Start)
        }
    }
}

@Composable
private fun MenuCard(title: String, subtitle: String, icon: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = SurfaceLight),
        shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, Border)
    ) {
        Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).background(Gold.copy(alpha = 0.13f), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                Text(icon, color = Gold, fontSize = 19.sp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                Text(title, color = Cream, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Start)
                Text(subtitle, color = Muted, fontSize = 10.sp, textAlign = TextAlign.Start)
            }
            Text("‹", color = Gold, fontSize = 24.sp)
        }
    }
}

@Composable
private fun SectionBanner(value: String, title: String, subtitle: String) {
    Card(colors = CardDefaults.cardColors(containerColor = SurfaceLight), shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, Border)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(value, color = Gold, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                Text(title, color = Cream, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Start)
                Text(subtitle, color = Color(0xFF85878E), fontSize = 10.sp, textAlign = TextAlign.Start)
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Text(label, color = Muted, fontSize = 11.sp, modifier = Modifier.width(96.dp), textAlign = TextAlign.Start)
        Text(value.ifBlank { "—" }, color = Cream, fontSize = 12.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Start)
    }
}

@Composable
private fun CaseRow(case: CaseRecord, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Surface),
        shape = RoundedCornerShape(15.dp), border = BorderStroke(1.dp, Border)
    ) {
        Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(5.dp).height(46.dp).background(if (case.status == "active") Gold else Mint, RoundedCornerShape(3.dp)))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                Text(case.title, color = Cream, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Start)
                Text("رقم ${case.caseNumber} · ${case.clientName ?: "—"}", color = Muted, fontSize = 10.sp, textAlign = TextAlign.Start)
            }
            Text(statusLabel(case.status), color = if (case.status == "active") Gold else Mint, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ClientRow(client: Profile, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Surface),
        shape = RoundedCornerShape(15.dp), border = BorderStroke(1.dp, Border)
    ) {
        Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).background(Gold.copy(alpha = 0.14f), CircleShape), contentAlignment = Alignment.Center) {
                Text(client.fullName.firstOrNull()?.toString() ?: "م", color = Gold, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                Text(client.fullName.ifBlank { client.username.orEmpty() }, color = Cream, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Start)
                Text(listOfNotNull(client.phone, client.username).joinToString(" · ").ifBlank { "—" }, color = Muted, fontSize = 10.sp, textAlign = TextAlign.Start)
            }
            Text("‹", color = Gold, fontSize = 22.sp)
        }
    }
}

@Composable
private fun NextHearingCard(hearing: HearingRecord, onClick: () -> Unit) {
    val (day, month, time) = splitDate(hearing.scheduledAt)
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = GoldSoft),
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(
                Modifier.size(56.dp, 64.dp).background(Color(0xFF17191E), RoundedCornerShape(13.dp)),
                verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(day, color = Color(0xFFF8E6B8), fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
                Text(month, color = Color(0xFFB7A878), fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                Text(hearing.caseTitle ?: hearing.purpose ?: "جلسة", color = Color(0xFF1C1B18), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Start)
                Text("${hearing.courtroom ?: "—"} · $time", color = Color(0xFF655331), fontSize = 10.sp, textAlign = TextAlign.Start)
            }
        }
    }
}

@Composable
private fun FilePickerField(file: PickedFile?, onPick: () -> Unit, onClear: () -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (file == null) {
            SecondaryButton("إرفاق ملف PDF أو صورة") { onPick() }
        } else {
            Row(Modifier.fillMaxWidth().background(Color(0xFF23252B), RoundedCornerShape(12.dp)).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(fileType(file.mimeType), color = Gold, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.background(Gold.copy(alpha = 0.12f), RoundedCornerShape(7.dp)).padding(horizontal = 6.dp, vertical = 4.dp))
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                    Text(file.name, color = Cream, fontSize = 11.sp, maxLines = 1, textAlign = TextAlign.Start)
                    Text(formatSize(file.size), color = Muted, fontSize = 9.sp, textAlign = TextAlign.Start)
                }
                Text("حذف", color = Danger, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { onClear() })
            }
        }
    }
}

// ============================================================
//  Cases
// ============================================================
@Composable
private fun CasesScreen(
    repository: LawRepository,
    data: PortalData,
    isAdmin: Boolean,
    loading: Boolean,
    onRefresh: () -> Unit,
    onMessage: (String) -> Unit,
    onOpenCase: (CaseRecord) -> Unit
) {
    var showAdd by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("all") }
    var number by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var court by remember { mutableStateOf("") }
    var judge by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var progress by remember { mutableStateOf("0") }
    var status by remember { mutableStateOf("active") }
    var type by remember { mutableStateOf("other") }
    var clientId by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val clients = data.clients
    val filtered = data.cases.filter { c ->
        (filter == "all" || c.status == filter) &&
            (search.isBlank() || c.title.contains(search, true) || c.caseNumber.contains(search, true) || (c.clientName ?: "").contains(search, true))
    }

    PageColumn {
        Header("القضايا", "سجل ودليل القضايا")
        SectionBanner(data.cases.size.twoDigits(), "إجمالي القضايا", "${data.cases.count { it.status == "active" }} نشطة · ${data.cases.count { it.status == "closed" }} مغلقة")

        if (isAdmin) {
            if (clients.isEmpty()) {
                EmptyState("أضف موكلًا أولًا من نافذة الموكلين ثم يمكنك تسجيل قضية.")
            } else {
                PrimaryButton(if (showAdd) "إغلاق النموذج" else "إضافة قضية جديدة") { showAdd = !showAdd }
            }
        }

        if (showAdd && isAdmin && clients.isNotEmpty()) {
            InputCard {
                ChoiceField("الموكل", clients.map { it.id to (it.fullName.ifBlank { it.username.orEmpty() }) }, clientId.ifBlank { clients.first().id }) { clientId = it }
                AppField(number, { number = it }, "رقم القضية")
                AppField(title, { title = it }, "عنوان القضية")
                ChoiceField("نوع القضية", listOf("commercial" to "تجارية", "civil" to "مدنية", "criminal" to "جزائية", "family" to "أحوال شخصية", "labor" to "عمالية", "administrative" to "إدارية", "other" to "أخرى"), type) { type = it }
                AppField(court, { court = it }, "المحكمة")
                AppField(judge, { judge = it }, "القاضي (اختياري)")
                StatusChips(listOf("active" to "نشطة", "pending" to "قيد الانتظار", "on_hold" to "موقوفة", "closed" to "مغلقة"), status) { status = it }
                AppField(progress, { progress = it.filter { ch -> ch.isDigit() } }, "نسبة التقدم 0-100", KeyboardType.Number)
                AppField(description, { description = it }, "وصف القضية", singleLine = false)
                PrimaryButton(if (busy) "جارٍ الحفظ..." else "حفظ القضية", enabled = !busy && number.isNotBlank() && title.isNotBlank()) {
                    busy = true
                    scope.launch {
                        runCatching {
                            repository.createCase(number, title, court, status, clientId.ifBlank { clients.first().id }, type, description, judge, progress.toIntOrNull() ?: 0)
                        }.onSuccess {
                            onMessage("تم حفظ القضية بنجاح.")
                            number = ""; title = ""; court = ""; judge = ""; description = ""; progress = "0"; status = "active"; showAdd = false
                            onRefresh()
                        }.onFailure { onMessage(friendlyError(it)) }
                        busy = false
                    }
                }
            }
        }

        SearchField(search, { search = it }, "بحث برقم أو عنوان القضية أو الموكل")
        FilterChips(listOf("all" to "الكل", "active" to "نشطة", "pending" to "قيد الانتظار", "closed" to "مغلقة"), filter) { filter = it }

        if (!loading && filtered.isEmpty()) EmptyState("لا توجد قضايا مطابقة.")
        filtered.forEach { case -> CaseRow(case) { onOpenCase(case) } }
    }
}

@Composable
private fun CaseDetailScreen(
    repository: LawRepository,
    data: PortalData,
    caseId: String,
    isAdmin: Boolean,
    onRefresh: () -> Unit,
    onMessage: (String) -> Unit,
    onBack: () -> Unit,
    onOpenSub: (String) -> Unit
) {
    val case = data.cases.firstOrNull { it.id == caseId }
    val scope = rememberCoroutineScope()
    var showHearing by remember { mutableStateOf(false) }
    var date by remember { mutableStateOf("") }
    var time by remember { mutableStateOf("09:00") }
    var room by remember { mutableStateOf("") }
    var purpose by remember { mutableStateOf("") }
    var judge by remember { mutableStateOf("") }
    var outcome by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var confirmArchive by remember { mutableStateOf(false) }

    PageColumn {
        Header("ملف القضية", case?.caseNumber ?: "القضية", onBack)
        if (case == null) {
            EmptyState("تعذر العثور على القضية.")
            return@PageColumn
        }

        Card(colors = CardDefaults.cardColors(containerColor = SurfaceLight), shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, Border)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(case.title, color = Cream, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Start)
                Text(statusLabel(case.status), color = if (case.status == "active") Gold else Mint, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Start)
                Spacer(Modifier.height(2.dp))
                InfoRow("الموكل", case.clientName ?: "—")
                InfoRow("النوع", caseTypeLabel(case.caseType))
                InfoRow("المحكمة", case.court ?: "—")
                InfoRow("القاضي", case.judge ?: "—")
                InfoRow("التقدم", "${case.progress}%")
                if (!case.description.isNullOrBlank()) InfoRow("الوصف", case.description)
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(progress = { case.progress.coerceIn(0, 100) / 100f }, modifier = Modifier.fillMaxWidth().height(5.dp), color = Gold, trackColor = Color(0xFF34363D))
            }
        }

        if (isAdmin) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryButton(if (showHearing) "إغلاق" else "إضافة جلسة", modifier = Modifier.weight(1f)) { showHearing = !showHearing }
                OutlinedButton(
                    onClick = { confirmArchive = true },
                    modifier = Modifier.weight(1f).height(46.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFE0B15A)),
                    shape = RoundedCornerShape(13.dp)
                ) { Text("أرشفة القضية", fontWeight = FontWeight.Bold) }
            }
        }

        if (showHearing && isAdmin) {
            InputCard {
                AppField(date, { date = it }, "التاريخ (YYYY-MM-DD)")
                AppField(time, { time = it }, "الوقت (HH:MM)")
                AppField(room, { room = it }, "القاعة / المكان")
                AppField(judge, { judge = it }, "القاضي (اختياري)")
                AppField(purpose, { purpose = it }, "سبب الجلسة")
                AppField(outcome, { outcome = it }, "القرار / نتيجة الجلسة (اختياري)", singleLine = false)
                PrimaryButton(if (busy) "..." else "حفظ الجلسة", enabled = !busy && date.isNotBlank() && time.isNotBlank()) {
                    busy = true
                    scope.launch {
                        runCatching { repository.createHearing(case.id, "${date.trim()}T${time.trim()}:00", room, purpose, judge, outcome) }
                            .onSuccess { onMessage("تمت إضافة الجلسة."); showHearing = false; date = ""; room = ""; purpose = ""; judge = ""; outcome = ""; onRefresh() }
                            .onFailure { onMessage(friendlyError(it)) }
                        busy = false
                    }
                }
            }
        }

        SectionTitle("جلسات القضية", "التقويم") { if (isAdmin) onOpenSub("calendar") }
        val hearings = data.hearings.filter { it.caseId == case.id }
        if (hearings.isEmpty()) EmptyState("لا توجد جلسات لهذه القضية.") else hearings.forEach { HearingCard(it, isAdmin) {} }

        SectionTitle("مستندات القضية")
        val docs = data.documents.filter { it.caseId == case.id }
        if (docs.isEmpty()) EmptyState("لا توجد مستندات مرتبطة بهذه القضية.") else docs.forEach { DocumentCard(repository, it, isAdmin, onMessage) { } }

        SectionTitle("الملف المالي")
        val invoices = data.invoices.filter { it.clientId == case.clientId }
        if (invoices.isEmpty()) EmptyState("لا توجد فواتير لهذا الموكل.") else invoices.forEach { InvoiceCard(repository, it, isAdmin, onMessage) { } }
    }

    if (confirmArchive && case != null) {
        AlertDialog(
            onDismissRequest = { confirmArchive = false },
            title = { Text("أرشفة القضية", fontWeight = FontWeight.ExtraBold) },
            text = { Text("سيتم نقل القضية إلى الأرشيف مع الاحتفاظ بنسخة كاملة منها.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmArchive = false
                    scope.launch {
                        runCatching { repository.archiveCase(case.id, "أرشفة من التطبيق") }
                            .onSuccess { onMessage("تمت أرشفة القضية."); onRefresh(); onBack() }
                            .onFailure { onMessage(friendlyError(it)) }
                    }
                }) { Text("أرشفة", color = Color(0xFFE0B15A), fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { confirmArchive = false }) { Text("إلغاء", color = Muted) } }
        )
    }
}

// ============================================================
//  Clients
// ============================================================
@Composable
private fun ClientsScreen(
    repository: LawRepository,
    data: PortalData,
    onRefresh: () -> Unit,
    onMessage: (String) -> Unit,
    onOpenClient: (Profile) -> Unit
) {
    var showAdd by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val filtered = data.clients.filter {
        search.isBlank() || it.fullName.contains(search, true) || (it.phone ?: "").contains(search, true) || (it.username ?: "").contains(search, true)
    }

    PageColumn {
        Header("الموكلون", "دليل الموكلين")
        SectionBanner(data.clients.size.twoDigits(), "إجمالي الموكلين", "يمكنك إنشاء حساب موكل معتمد مباشرة")
        PrimaryButton(if (showAdd) "إغلاق النموذج" else "زر موكل جديد") { showAdd = !showAdd }

        if (showAdd) {
            InputCard {
                Text("بيانات الموكل", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Start)
                AppField(fullName, { fullName = it }, "اسم الموكل الكامل")
                AppField(username, { username = it }, "اسم المستخدم للدخول")
                AppField(phone, { phone = it }, "رقم الجوال", KeyboardType.Phone)
                AppField(password, { password = it }, "كلمة المرور", KeyboardType.Password)
                AppField(code, { code = it }, "رقم/كود الملف (اختياري)")
                AppField(notes, { notes = it }, "ملاحظات (اختياري)", singleLine = false)
                PrimaryButton(if (busy) "جارٍ الإنشاء..." else "إنشاء حساب الموكل", enabled = !busy && fullName.isNotBlank() && username.trim().length >= 3 && phone.trim().length >= 7 && password.length >= 6) {
                    busy = true
                    scope.launch {
                        runCatching { repository.adminCreateClient(fullName, username, phone, password) }
                            .onSuccess { newId ->
                                if ((code.isNotBlank() || notes.isNotBlank()) && newId.isNotBlank()) {
                                    runCatching { repository.adminUpdateClient(newId, fullName, username, phone, code, notes) }
                                }
                                onMessage("تم إنشاء حساب الموكل واعتماده.")
                                fullName = ""; username = ""; phone = ""; password = ""; code = ""; notes = ""; showAdd = false
                                onRefresh()
                            }
                            .onFailure { onMessage(friendlyError(it)) }
                        busy = false
                    }
                }
            }
        }

        SearchField(search, { search = it }, "بحث بالاسم أو الجوال أو اسم المستخدم")
        if (filtered.isEmpty()) EmptyState("لا يوجد موكلون مطابقون.")
        filtered.forEach { ClientRow(it) { onOpenClient(it) } }
    }
}

@Composable
private fun ClientDetailScreen(
    repository: LawRepository,
    data: PortalData,
    clientId: String,
    onRefresh: () -> Unit,
    onMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    val client = data.clients.firstOrNull { it.id == clientId }
    val scope = rememberCoroutineScope()
    var edit by remember { mutableStateOf(false) }
    var fullName by remember(clientId) { mutableStateOf(client?.fullName.orEmpty()) }
    var username by remember(clientId) { mutableStateOf(client?.username.orEmpty()) }
    var phone by remember(clientId) { mutableStateOf(client?.phone.orEmpty()) }
    var code by remember(clientId) { mutableStateOf(client?.clientCode.orEmpty()) }
    var notes by remember(clientId) { mutableStateOf(client?.notes.orEmpty()) }
    var confirmDelete by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }

    PageColumn {
        Header("ملف الموكل", client?.fullName ?: "الموكل", onBack)
        if (client == null) {
            EmptyState("تعذر العثور على الموكل.")
            return@PageColumn
        }

        Card(colors = CardDefaults.cardColors(containerColor = SurfaceLight), shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, Border)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(client.fullName.ifBlank { client.username.orEmpty() }, color = Cream, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Start)
                InfoRow("اسم المستخدم", client.username ?: "—")
                InfoRow("الجوال", client.phone ?: "—")
                InfoRow("كود الملف", client.clientCode ?: "—")
                InfoRow("ملاحظات", client.notes ?: "—")
                InfoRow("الحالة", if (client.status == "approved") "معتمد" else client.status)
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SecondaryButton(if (edit) "إغلاق" else "تعديل البيانات", modifier = Modifier.weight(1f)) { edit = !edit }
            OutlinedButton(
                onClick = { confirmDelete = true },
                modifier = Modifier.weight(1f).height(46.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Danger),
                shape = RoundedCornerShape(13.dp)
            ) { Text("حذف الموكل", fontWeight = FontWeight.Bold) }
        }

        if (edit) {
            InputCard {
                AppField(fullName, { fullName = it }, "الاسم")
                AppField(username, { username = it }, "اسم المستخدم")
                AppField(phone, { phone = it }, "رقم الجوال", KeyboardType.Phone)
                AppField(code, { code = it }, "كود الملف")
                AppField(notes, { notes = it }, "ملاحظات", singleLine = false)
                PrimaryButton(if (busy) "..." else "حفظ التعديلات", enabled = !busy) {
                    busy = true
                    scope.launch {
                        runCatching { repository.adminUpdateClient(client.id, fullName, username, phone, code, notes) }
                            .onSuccess { onMessage("تم تحديث بيانات الموكل."); edit = false; onRefresh() }
                            .onFailure { onMessage(friendlyError(it)) }
                        busy = false
                    }
                }
            }
        }

        SectionTitle("قضايا الموكل")
        val cases = data.cases.filter { it.clientId == client.id }
        if (cases.isEmpty()) EmptyState("لا توجد قضايا مسجلة.") else cases.forEach { CaseRow(it) { } }

        SectionTitle("المستندات")
        val docs = data.documents.filter { it.clientId == client.id || it.clientName == client.fullName }
        if (docs.isEmpty()) EmptyState("لا توجد مستندات.") else docs.take(8).forEach { DocumentCard(repository, it, true, onMessage) { } }

        SectionTitle("الملف المالي")
        val invoices = data.invoices.filter { it.clientId == client.id }
        if (invoices.isEmpty()) EmptyState("لا توجد فواتير.") else invoices.forEach { InvoiceCard(repository, it, true, onMessage) { } }

        SectionTitle("الاستشارات")
        val consultations = data.consultations.filter { it.clientId == client.id }
        if (consultations.isEmpty()) EmptyState("لا توجد استشارات.") else consultations.forEach { ConsultationCard(it) }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("حذف الموكل", fontWeight = FontWeight.ExtraBold) },
            text = { Text("سيتم حذف حساب «${client?.fullName}» نهائيًا إن لم تكن لديه قضايا أو مستندات أو فواتير.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    val id = client?.id ?: return@TextButton
                    scope.launch {
                        runCatching { repository.adminDeleteClient(id) }
                            .onSuccess { onMessage("تم حذف الموكل."); onRefresh(); onBack() }
                            .onFailure { onMessage(friendlyError(it)) }
                    }
                }) { Text("حذف", color = Danger, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("إلغاء", color = Muted) } }
        )
    }
}

// ============================================================
//  Documents
// ============================================================
@Composable
private fun DocumentsScreen(
    repository: LawRepository,
    data: PortalData,
    isAdmin: Boolean,
    onRefresh: () -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showAdd by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf("all") }
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("other") }
    var caseId by remember { mutableStateOf("") }
    var clientId by remember { mutableStateOf("") }
    var direction by remember { mutableStateOf("to_client") }
    var picked by remember { mutableStateOf<PickedFile?>(null) }
    var busy by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching { readPickedFile(context, uri) }
                    .onSuccess { picked = it }
                    .onFailure { onMessage("تعذر قراءة الملف المحدد.") }
            }
        }
    }

    val list = data.documents.filter {
        filter == "all" || it.direction == filter
    }

    PageColumn {
        Header("المستندات", if (isAdmin) "الملفات والأرشيف الإلكتروني" else "ملفاتك المرسلة والمستلمة")
        SectionBanner(data.documents.size.twoDigits(), "ملف محفوظ", "PDF وصور — محفوظة بأمان في قاعدة البيانات")
        PrimaryButton(if (showAdd) "إغلاق" else if (isAdmin) "إضافة مستند" else "إرسال ملف إلى مدير النظام") { showAdd = !showAdd }

        if (showAdd) {
            InputCard {
                AppField(title, { title = it }, "عنوان المستند")
                ChoiceField("التصنيف", listOf("contract" to "عقد", "memo" to "مذكرة", "power_of_attorney" to "توكيل", "judgment" to "حكم", "notice" to "إنذار", "evidence" to "دليل", "invoice" to "فاتورة", "other" to "أخرى"), category) { category = it }
                if (isAdmin) {
                    ChoiceField("الموكل", data.clients.map { it.id to (it.fullName.ifBlank { it.username.orEmpty() }) }, clientId.ifBlank { data.clients.firstOrNull()?.id.orEmpty() }) { clientId = it }
                    val clientCases = data.cases.filter { it.clientId == (clientId.ifBlank { data.clients.firstOrNull()?.id }) }
                    ChoiceField("القضية (اختياري)", listOf("" to "بدون قضية") + clientCases.map { it.id to "${it.title} (${it.caseNumber})" }, caseId) { caseId = it }
                    StatusChips(listOf("to_client" to "إلى الموكل", "to_admin" to "من الموكل"), direction) { direction = it }
                }
                FilePickerField(picked, onPick = { picker.launch(arrayOf("application/pdf", "image/*")) }, onClear = { picked = null })
                PrimaryButton(if (busy) "جارٍ الرفع..." else "حفظ المستند", enabled = !busy && title.isNotBlank() && picked != null) {
                    busy = true
                    scope.launch {
                        runCatching {
                            repository.createDocument(
                                title = title,
                                category = category,
                                caseId = caseId.ifBlank { null },
                                targetClientId = if (isAdmin) clientId.ifBlank { data.clients.firstOrNull()?.id } else null,
                                direction = if (isAdmin) direction else "to_admin",
                                file = picked
                            )
                        }.onSuccess {
                            onMessage("تم حفظ المستند بنجاح.")
                            if (isAdmin && picked != null && DriveVault.isLinked(context)) {
                                val mirror = picked!!
                                scope.launch(Dispatchers.IO) { DriveVault.save(context, mirror.name, mirror.mimeType, mirror.bytes) }
                            }
                            title = ""; category = "other"; caseId = ""; picked = null; showAdd = false
                            onRefresh()
                        }.onFailure { onMessage(friendlyError(it)) }
                        busy = false
                    }
                }
            }
        }

        FilterChips(
            if (isAdmin) listOf("all" to "الكل", "to_client" to "الصادرة", "to_admin" to "الواردة") else listOf("all" to "الكل", "to_admin" to "المرسلة", "to_client" to "المستلمة"),
            filter
        ) { filter = it }

        if (list.isEmpty()) EmptyState("لا توجد مستندات بعد.")
        list.forEach { doc -> DocumentCard(repository, doc, isAdmin, onMessage) { onRefresh() } }
    }
}

@Composable
private fun DocumentCard(
    repository: LawRepository,
    doc: DocumentRecord,
    isAdmin: Boolean,
    onMessage: (String) -> Unit,
    onChanged: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    Card(colors = CardDefaults.cardColors(containerColor = Surface), shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, Border)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(fileType(doc.mimeType), color = Gold, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.background(Gold.copy(alpha = 0.12f), RoundedCornerShape(7.dp)).padding(horizontal = 6.dp, vertical = 4.dp))
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                    Text(doc.title, color = Cream, fontSize = 13.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Start)
                    Text(
                        listOfNotNull(doc.clientName, categoryLabel(doc.category), formatSize(doc.sizeBytes), shortDate(doc.createdAt)).joinToString(" · "),
                        color = Muted, fontSize = 9.sp, textAlign = TextAlign.Start
                    )
                }
                Text(if (doc.direction == "to_admin") "واردة" else "صادرة", color = if (doc.direction == "to_admin") Mint else Gold, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (doc.storagePath != null) {
                    SecondaryButton("فتح الملف", modifier = Modifier.weight(1f)) {
                        scope.launch {
                            runCatching { repository.signedUrl(doc.storagePath) }
                                .onSuccess { url ->
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                                        .onFailure { onMessage("لا يوجد تطبيق لعرض هذا الملف.") }
                                }
                                .onFailure { onMessage(friendlyError(it)) }
                        }
                    }
                }
                if (isAdmin) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                runCatching { repository.archiveDocument(doc.id, "أرشفة من التطبيق") }
                                    .onSuccess { onMessage("تمت أرشفة المستند."); onChanged() }
                                    .onFailure { onMessage(friendlyError(it)) }
                            }
                        },
                        modifier = Modifier.weight(1f).height(46.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFE0B15A)),
                        shape = RoundedCornerShape(13.dp)
                    ) { Text("أرشفة", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

// ============================================================
//  Sessions / calendar
// ============================================================
@Composable
private fun SessionsScreen(data: PortalData, isAdmin: Boolean) {
    PageColumn {
        Header("الجلسات والقرارات", "جلسات قضاياك وقراراتها")
        val hearings = data.hearings.sortedBy { it.scheduledAt }
        if (hearings.isEmpty()) EmptyState("لا توجد جلسات بعد.")
        hearings.forEach { HearingCard(it, isAdmin) {} }
    }
}

@Composable
private fun CalendarScreen(
    repository: LawRepository,
    data: PortalData,
    loading: Boolean,
    onRefresh: () -> Unit,
    onMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    var showAdd by remember { mutableStateOf(false) }
    var caseId by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("") }
    var time by remember { mutableStateOf("09:00") }
    var room by remember { mutableStateOf("") }
    var judge by remember { mutableStateOf("") }
    var purpose by remember { mutableStateOf("") }
    var outcome by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var decisionFor by remember { mutableStateOf<HearingRecord?>(null) }
    val scope = rememberCoroutineScope()

    PageColumn {
        Header("التقويم القضائي", "الجلسات والمواعيد والقرارات", onBack)
        PrimaryButton(if (showAdd) "إغلاق" else "إضافة جلسة", enabled = data.cases.isNotEmpty()) { showAdd = !showAdd }
        if (data.cases.isEmpty()) EmptyState("أضف قضية أولًا من نافذة القضايا.")

        if (showAdd && data.cases.isNotEmpty()) {
            InputCard {
                ChoiceField("القضية", data.cases.map { it.id to "${it.title} (${it.caseNumber})" }, caseId.ifBlank { data.cases.first().id }) { caseId = it }
                AppField(date, { date = it }, "التاريخ (YYYY-MM-DD)")
                AppField(time, { time = it }, "الوقت (HH:MM)")
                AppField(room, { room = it }, "القاعة / المكان")
                AppField(judge, { judge = it }, "القاضي (اختياري)")
                AppField(purpose, { purpose = it }, "سبب الجلسة")
                AppField(outcome, { outcome = it }, "القرار (اختياري)", singleLine = false)
                PrimaryButton(if (busy) "..." else "حفظ الجلسة", enabled = !busy && date.isNotBlank() && time.isNotBlank()) {
                    busy = true
                    scope.launch {
                        runCatching {
                            repository.createHearing(caseId.ifBlank { data.cases.first().id }, "${date.trim()}T${time.trim()}:00", room, purpose, judge, outcome)
                        }.onSuccess {
                            onMessage("تمت إضافة الجلسة.")
                            date = ""; room = ""; purpose = ""; judge = ""; outcome = ""; showAdd = false
                            onRefresh()
                        }.onFailure { onMessage(friendlyError(it)) }
                        busy = false
                    }
                }
            }
        }

        if (!loading && data.hearings.isEmpty()) EmptyState("لا توجد جلسات مضافة بعد.")
        data.hearings.forEach { hearing ->
            HearingCard(hearing, true) { decisionFor = hearing }
        }
    }

    decisionFor?.let { hearing ->
        HearingDecisionDialog(
            hearing = hearing,
            onDismiss = { decisionFor = null },
            onSave = { o, n, s ->
                scope.launch {
                    runCatching { repository.updateHearingOutcome(hearing.id, o, n, s) }
                        .onSuccess { onMessage("تم تحديث قرار الجلسة."); decisionFor = null; onRefresh() }
                        .onFailure { onMessage(friendlyError(it)) }
                }
            }
        )
    }
}

@Composable
private fun HearingDecisionDialog(
    hearing: HearingRecord,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var outcome by remember { mutableStateOf(hearing.outcome.orEmpty()) }
    var nextSteps by remember { mutableStateOf(hearing.nextSteps.orEmpty()) }
    var status by remember { mutableStateOf(hearing.status) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("قرار الجلسة", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(hearing.caseTitle ?: "جلسة", color = Gold, fontSize = 12.sp)
                AppField(outcome, { outcome = it }, "القرار / النتيجة", singleLine = false)
                AppField(nextSteps, { nextSteps = it }, "الخطوات القادمة", singleLine = false)
                StatusChips(listOf("scheduled" to "مجدولة", "postponed" to "مؤجلة", "completed" to "مكتملة", "cancelled" to "ملغاة"), status) { status = it }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(outcome, nextSteps, status) }) { Text("حفظ", color = Gold, fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء", color = Muted) } }
    )
}

@Composable
private fun HearingCard(hearing: HearingRecord, isAdmin: Boolean, onClick: () -> Unit) {
    val (day, month, time) = splitDate(hearing.scheduledAt)
    Card(
        modifier = Modifier.fillMaxWidth().clickable(enabled = isAdmin, onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Surface),
        shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, Border)
    ) {
        Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(48.dp)) {
                Text(day, color = Gold, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                Text(month, color = Muted, fontSize = 9.sp)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                Text(hearing.caseTitle ?: hearing.purpose ?: "جلسة", color = Cream, fontSize = 13.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Start)
                Text("${hearing.courtroom ?: "—"} · $time · ${statusLabel(hearing.status)}", color = Muted, fontSize = 10.sp, textAlign = TextAlign.Start)
                if (!hearing.outcome.isNullOrBlank()) Text("القرار: ${hearing.outcome}", color = Mint, fontSize = 10.sp, textAlign = TextAlign.Start)
                if (!hearing.nextSteps.isNullOrBlank()) Text("التالي: ${hearing.nextSteps}", color = Color(0xFFB7A878), fontSize = 10.sp, textAlign = TextAlign.Start)
            }
            if (isAdmin) Text("تعديل", color = Gold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}

// ============================================================
//  Consultations
// ============================================================
@Composable
private fun ConsultationsScreen(
    repository: LawRepository,
    data: PortalData,
    onRefresh: () -> Unit,
    onMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    val isAdmin = data.isAdmin
    var mode by remember { mutableStateOf("in_person") }
    var subject by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    PageColumn {
        Header("الاستشارات", if (isAdmin) "الطلبات الواردة" else "طلب استشارة", onBack)
        if (!isAdmin) {
            InputCard {
                StatusChips(listOf("in_person" to "حضورية", "video" to "مرئية", "written" to "مكتوبة"), mode) { mode = it }
                AppField(subject, { subject = it }, "موضوع الاستشارة")
                AppField(details, { details = it }, "تفاصيل الاستشارة", singleLine = false)
                PrimaryButton(if (busy) "جارٍ الإرسال..." else "إرسال طلب الاستشارة", enabled = !busy && subject.isNotBlank()) {
                    busy = true
                    scope.launch {
                        runCatching { repository.requestConsultation(mode, subject, details) }
                            .onSuccess { onMessage("تم إرسال طلب الاستشارة."); subject = ""; details = ""; onRefresh() }
                            .onFailure { onMessage(friendlyError(it)) }
                        busy = false
                    }
                }
            }
        }

        if (data.consultations.isEmpty()) EmptyState("لا توجد استشارات.")
        data.consultations.forEach { consultation ->
            ConsultationCard(consultation)
            if (isAdmin) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("confirmed" to "تأكيد", "completed" to "إكمال", "cancelled" to "إلغاء").forEach { (value, label) ->
                        Text(
                            label, color = Gold, fontSize = 10.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f).background(Surface, RoundedCornerShape(9.dp)).border(1.dp, Border, RoundedCornerShape(9.dp))
                                .clickable {
                                    scope.launch {
                                        runCatching { repository.updateConsultationStatus(consultation.id, value) }
                                            .onSuccess { onMessage("تم تحديث حالة الاستشارة."); onRefresh() }
                                            .onFailure { onMessage(friendlyError(it)) }
                                    }
                                }.padding(vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ConsultationCard(c: ConsultationRecord) {
    Card(colors = CardDefaults.cardColors(containerColor = Surface), shape = RoundedCornerShape(15.dp), border = BorderStroke(1.dp, Border)) {
        Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(c.subject, color = Cream, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Start)
                Text(statusLabel(c.status), color = Gold, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
            Text(listOfNotNull(c.clientName, modeLabel(c.mode), shortDate(c.createdAt ?: "")).joinToString(" · "), color = Muted, fontSize = 10.sp, textAlign = TextAlign.Start)
            if (!c.details.isNullOrBlank()) Text(c.details, color = Color(0xFFB7B9C0), fontSize = 10.sp, textAlign = TextAlign.Start)
        }
    }
}

// ============================================================
//  Finance
// ============================================================
@Composable
private fun FinanceScreen(
    repository: LawRepository,
    data: PortalData,
    onRefresh: () -> Unit,
    onMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showAdd by remember { mutableStateOf(false) }
    var number by remember { mutableStateOf("") }
    var clientId by remember { mutableStateOf("") }
    var total by remember { mutableStateOf("") }
    var paid by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("unpaid") }
    var picked by remember { mutableStateOf<PickedFile?>(null) }
    var busy by remember { mutableStateOf(false) }
    var paymentFor by remember { mutableStateOf<InvoiceRecord?>(null) }
    var pendingSms by remember { mutableStateOf<Pair<String, String>?>(null) }

    val smsPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val payload = pendingSms
        if (granted && payload != null) {
            if (sendSms(payload.first, payload.second)) onMessage("تم إرسال رسالة SMS للموكل.") else onMessage("تعذر إرسال الرسالة النصية.")
        } else if (!granted) {
            onMessage("لم يتم منح صلاحية إرسال الرسائل، وتم حفظ الإشعار داخل التطبيق.")
        }
        pendingSms = null
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching { readPickedFile(context, uri) }.onSuccess { picked = it }.onFailure { onMessage("تعذر قراءة الملف.") }
            }
        }
    }

    fun notifyClient(phone: String?, message: String) {
        if (phone.isNullOrBlank()) return
        val granted = context.checkSelfPermission(android.Manifest.permission.SEND_SMS) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (granted) {
            if (sendSms(phone, message)) onMessage("تم إرسال رسالة SMS للموكل.") else onMessage("تعذر إرسال الرسالة النصية.")
        } else {
            pendingSms = phone to message
            smsPermission.launch(android.Manifest.permission.SEND_SMS)
        }
    }

    val totalAll = data.invoices.sumOf { it.total }
    val paidAll = data.invoices.sumOf { it.paid }
    val remainingAll = (totalAll - paidAll).coerceAtLeast(0.0)

    PageColumn {
        Header("الملف المالي", "الفواتير والمدفوعات — مدير النظام", onBack)
        Card(colors = CardDefaults.cardColors(containerColor = GoldSoft), shape = RoundedCornerShape(18.dp)) {
            Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                FinanceStat("المتبقي", money(remainingAll))
                FinanceStat("المدفوع", money(paidAll))
                FinanceStat("إجمالي الأتعاب", money(totalAll))
            }
        }

        PrimaryButton(if (showAdd) "إغلاق" else "إضافة فاتورة") { showAdd = !showAdd }
        if (showAdd) {
            if (data.clients.isEmpty()) {
                EmptyState("أضف موكلًا أولًا.")
            } else {
                InputCard {
                    ChoiceField("الموكل", data.clients.map { it.id to (it.fullName.ifBlank { it.username.orEmpty() }) }, clientId.ifBlank { data.clients.first().id }) { clientId = it }
                    AppField(number, { number = it }, "رقم الفاتورة")
                    AppField(total, { total = it.filter { c -> c.isDigit() || c == '.' } }, "إجمالي المبلغ", KeyboardType.Number)
                    AppField(paid, { paid = it.filter { c -> c.isDigit() || c == '.' } }, "المبلغ المدفوع", KeyboardType.Number)
                    StatusChips(listOf("unpaid" to "غير مدفوعة", "partial" to "جزئية", "paid" to "مدفوعة"), status) { status = it }
                    FilePickerField(picked, onPick = { picker.launch(arrayOf("application/pdf", "image/*")) }, onClear = { picked = null })
                    PrimaryButton(if (busy) "جارٍ الحفظ..." else "حفظ الفاتورة", enabled = !busy && number.isNotBlank()) {
                        busy = true
                        scope.launch {
                            runCatching {
                                repository.createInvoice(number, clientId.ifBlank { data.clients.first().id }, total.toDoubleOrNull() ?: 0.0, paid.toDoubleOrNull() ?: 0.0, status, picked)
                            }.onSuccess {
                                onMessage("تم حفظ الفاتورة.")
                                if (picked != null && DriveVault.isLinked(context)) {
                                    val mirror = picked!!
                                    scope.launch(Dispatchers.IO) { DriveVault.save(context, mirror.name, mirror.mimeType, mirror.bytes) }
                                }
                                number = ""; total = ""; paid = ""; status = "unpaid"; picked = null; showAdd = false
                                onRefresh()
                            }.onFailure { onMessage(friendlyError(it)) }
                            busy = false
                        }
                    }
                }
            }
        }

        if (data.invoices.isEmpty()) EmptyState("لا توجد فواتير بعد.")
        data.invoices.forEach { invoice ->
            InvoiceCard(repository, invoice, true, onMessage) { paymentFor = invoice }
        }
    }

    paymentFor?.let { invoice ->
        PaymentDialog(
            invoice = invoice,
            onDismiss = { paymentFor = null },
            onSave = { amount, method, reference ->
                scope.launch {
                    runCatching { repository.recordPayment(invoice.id, amount, method, reference) }
                        .onSuccess { result ->
                            onMessage("تم قيد الدفعة. المتبقي: ${money(result.remaining)}")
                            paymentFor = null
                            val msg = "تم تسجيل دفعة بمبلغ ${money(amount)} لفاتورة ${invoice.invoiceNumber}. المبلغ المتبقي: ${money(result.remaining)}. مكتب المحامي د.عبدالناصر النجار"
                            notifyClient(result.clientPhone ?: invoice.let { inv -> data.clients.firstOrNull { it.id == inv.clientId }?.phone }, msg)
                            onRefresh()
                        }
                        .onFailure { onMessage(friendlyError(it)) }
                }
            }
        )
    }
}

@Composable
private fun PaymentDialog(
    invoice: InvoiceRecord,
    onDismiss: () -> Unit,
    onSave: (Double, String, String) -> Unit
) {
    var amount by remember { mutableStateOf("") }
    var method by remember { mutableStateOf("cash") }
    var reference by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تسجيل دفعة", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("فاتورة ${invoice.invoiceNumber} — ${invoice.clientName ?: ""}", color = Gold, fontSize = 11.sp)
                Text("المتبقي: ${money((invoice.total - invoice.paid).coerceAtLeast(0.0))}", color = Cream, fontSize = 12.sp)
                AppField(amount, { amount = it.filter { c -> c.isDigit() || c == '.' } }, "المبلغ المدفوع", KeyboardType.Number)
                StatusChips(listOf("cash" to "نقدًا", "transfer" to "تحويل", "card" to "شبكة"), method) { method = it }
                AppField(reference, { reference = it }, "مرجع الدفعة (اختياري)")
            }
        },
        confirmButton = {
            TextButton(
                enabled = (amount.toDoubleOrNull() ?: 0.0) > 0,
                onClick = { onSave(amount.toDoubleOrNull() ?: 0.0, method, reference) }
            ) { Text("قيد الدفعة وإشعار الموكل", color = Gold, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء", color = Muted) } }
    )
}

@Composable
private fun InvoiceCard(
    repository: LawRepository,
    invoice: InvoiceRecord,
    isAdmin: Boolean,
    onMessage: (String) -> Unit,
    onRecordPayment: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    Card(colors = CardDefaults.cardColors(containerColor = Surface), shape = RoundedCornerShape(15.dp), border = BorderStroke(1.dp, Border)) {
        Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                    Text("فاتورة ${invoice.invoiceNumber}", color = Cream, fontSize = 13.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Start)
                    Text(invoice.clientName ?: "—", color = Muted, fontSize = 10.sp, textAlign = TextAlign.Start)
                }
                Text(statusLabel(invoice.status), color = when (invoice.status) {
                    "paid" -> Mint; "overdue" -> Danger; else -> Gold
                }, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            Text("الإجمالي ${money(invoice.total)} · المدفوع ${money(invoice.paid)} · المتبقي ${money((invoice.total - invoice.paid).coerceAtLeast(0.0))}", color = Color(0xFFB7B9C0), fontSize = 10.sp, textAlign = TextAlign.Start)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (invoice.attachmentPath != null) {
                    SecondaryButton("فتح المرفق", modifier = Modifier.weight(1f)) {
                        scope.launch {
                            runCatching { repository.signedUrl(invoice.attachmentPath) }
                                .onSuccess { url ->
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                                        .onFailure { onMessage("لا يوجد تطبيق لعرض الملف.") }
                                }
                                .onFailure { onMessage(friendlyError(it)) }
                        }
                    }
                }
                if (isAdmin && invoice.status != "paid") {
                    SecondaryButton("تسجيل دفعة", modifier = Modifier.weight(1f)) { onRecordPayment() }
                }
            }
        }
    }
}

@Composable
private fun FinanceStat(title: String, amount: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(amount, color = Background, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
        Text(title, color = Color(0xFF655331), fontSize = 9.sp)
    }
}

// ============================================================
//  Archive
// ============================================================
@Composable
private fun ArchiveScreen(
    repository: LawRepository,
    onRefresh: () -> Unit,
    onMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    var records by remember { mutableStateOf<List<ArchiveRecord>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reloadKey by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(reloadKey) {
        loading = true
        runCatching { repository.listArchive() }
            .onSuccess { records = it; error = null }
            .onFailure { error = friendlyError(it) }
        loading = false
    }

    PageColumn {
        Header("الأرشيف", "السجلات المؤرشفة والاستعادة", onBack)
        if (loading) Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Gold) }
        if (error != null) Text(error!!, color = Danger, fontSize = 11.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
        if (!loading && records.isEmpty()) EmptyState("الأرشيف فارغ.")
        records.forEach { record ->
            Card(colors = CardDefaults.cardColors(containerColor = Surface), shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, Border)) {
                Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            when (record.entityType) { "case" -> "قضية"; "document" -> "مستند"; "consultation" -> "استشارة"; "invoice" -> "فاتورة"; else -> record.entityType },
                            color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Start
                        )
                        Text(shortDate(record.archivedAt), color = Muted, fontSize = 9.sp)
                    }
                    if (!record.reason.isNullOrBlank()) Text(record.reason, color = Color(0xFFB7B9C0), fontSize = 10.sp, textAlign = TextAlign.Start)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (record.restoredAt.isNullOrBlank()) {
                            SecondaryButton("استعادة", modifier = Modifier.weight(1f)) {
                                scope.launch {
                                    runCatching { repository.restoreArchive(record.id) }
                                        .onSuccess { onMessage("تمت الاستعادة."); reloadKey++; onRefresh() }
                                        .onFailure { onMessage(friendlyError(it)) }
                                }
                            }
                        } else {
                            Text("تمت الاستعادة", color = Mint, fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }
}

// ============================================================
//  User administration
// ============================================================
@Composable
private fun AdminUsersScreen(repository: LawRepository, onBack: () -> Unit) {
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
            .onSuccess { users = it; error = null }
            .onFailure { error = friendlyError(it) }
        loading = false
    }

    fun decide(user: Profile, status: String) {
        if (busyId != null) return
        scope.launch {
            busyId = user.id
            message = null
            runCatching { repository.setUserStatus(user.id, status) }
                .onSuccess { message = if (status == "approved") "تم اعتماد المستخدم بنجاح." else "تم رفض المستخدم." }
                .onFailure { message = friendlyError(it) }
            busyId = null
            reload()
        }
    }

    LaunchedEffect(reloadKey) { reload() }

    ScreenFrame {
        PageColumn {
            Header("إدارة المستخدمين", "اعتماد الحسابات أو رفضها أو حذفها", onBack)
            if (loading) Box(Modifier.fillMaxWidth().padding(vertical = 30.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Gold) }
            error?.let { Text(it, color = Danger, fontSize = 12.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start) }
            message?.let { Text(it, color = Mint, fontSize = 12.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start) }
            if (!loading && users.isEmpty()) EmptyState("لا يوجد مستخدمون لعرضهم.")

            users.forEach { user ->
                AdminUserCard(
                    user = user, busy = busyId == user.id,
                    onApprove = { decide(user, "approved") },
                    onReject = { decide(user, "rejected") },
                    onDelete = { deleteTarget = user }
                )
            }

            SecondaryButton("تحديث القائمة") { message = null; reloadKey++ }
        }
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { if (busyId == null) deleteTarget = null },
            title = { Text("حذف المستخدم", fontWeight = FontWeight.ExtraBold) },
            text = { Text("سيتم حذف حساب «${target.username ?: target.fullName.ifBlank { "مستخدم" }}» نهائيًا. لا يمكن التراجع عن هذه العملية.") },
            confirmButton = {
                TextButton(
                    enabled = busyId == null,
                    onClick = {
                        scope.launch {
                            busyId = target.id
                            message = null
                            runCatching { repository.deleteUser(target.id) }
                                .onSuccess { message = "تم حذف المستخدم." }
                                .onFailure { message = friendlyError(it) }
                            busyId = null
                            deleteTarget = null
                            reload()
                        }
                    }
                ) { Text("حذف", color = Danger, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }, enabled = busyId == null) { Text("إلغاء", color = Muted) } }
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
    val statusColor = when (user.status) { "approved" -> Mint; "rejected" -> Danger; else -> Gold }
    val statusText = when (user.status) { "approved" -> "معتمد"; "rejected" -> "مرفوض"; else -> "بانتظار الاعتماد" }

    Card(colors = CardDefaults.cardColors(containerColor = SurfaceLight), shape = RoundedCornerShape(17.dp), border = BorderStroke(1.dp, Border)) {
        Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(statusText, color = statusColor, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.background(statusColor.copy(alpha = 0.14f), RoundedCornerShape(7.dp)).padding(horizontal = 7.dp, vertical = 4.dp))
                Spacer(Modifier.weight(1f))
                Column(horizontalAlignment = Alignment.Start) {
                    Text(user.username?.takeIf { it.isNotBlank() } ?: user.fullName.ifBlank { "مستخدم" }, color = Cream, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Start)
                    Text(listOfNotNull(user.phone?.takeIf { it.isNotBlank() }, roleLabel(user.role)).joinToString(" · "), color = Muted, fontSize = 10.sp, textAlign = TextAlign.Start)
                }
            }
            if (isAdmin) {
                Text("حساب مدير النظام — لا يمكن تعديله من هنا.", color = Color(0xFF85878E), fontSize = 10.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    AdminAction(if (busy) "..." else "اعتماد", Mint, !busy && user.status != "approved", Modifier.weight(1f), onApprove)
                    AdminAction("رفض", Color(0xFFE0B15A), !busy && user.status != "rejected", Modifier.weight(1f), onReject)
                    AdminAction("حذف", Danger, !busy, Modifier.weight(1f), onDelete)
                }
            }
        }
    }
}

@Composable
private fun AdminAction(text: String, color: Color, enabled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Text(
        text, color = if (enabled) color else Color(0xFF6A6C74), fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
        modifier = modifier.background(color.copy(alpha = if (enabled) 0.14f else 0.05f), RoundedCornerShape(11.dp))
            .border(1.dp, color.copy(alpha = if (enabled) 0.5f else 0.15f), RoundedCornerShape(11.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 10.dp)
    )
}

// ============================================================
//  Settings (admin) + client profile
// ============================================================
@Composable
private fun AdminSettingsScreen(
    repository: LawRepository,
    data: PortalData,
    onRefresh: () -> Unit,
    onMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var gEmail by remember { mutableStateOf("") }
    var gPass by remember { mutableStateOf("") }
    var loaded by remember { mutableStateOf(false) }
    var backupJson by remember { mutableStateOf<String?>(null) }
    var driveLinked by remember { mutableStateOf(DriveVault.isLinked(context)) }
    var driveFolderName by remember { mutableStateOf(DriveVault.folderName(context)) }
    var uploading by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        runCatching { repository.getSetting("google_drive") }
            .onSuccess { json ->
                if (json != null) {
                    gEmail = json.optString("email")
                    gPass = json.optString("app_password")
                }
            }
        loaded = true
    }

    val createBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val json = backupJson
        if (uri != null && json != null) {
            runCatching { context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) } }
                .onSuccess { onMessage("تم حفظ النسخة الاحتياطية.") }
                .onFailure { onMessage("تعذر حفظ النسخة الاحتياطية.") }
        }
    }

    val pickDriveFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null && DriveVault.connect(context, uri)) {
            driveLinked = true
            driveFolderName = DriveVault.folderName(context)
            onMessage("تم ربط مجلد Google Drive بنجاح — ستُنسخ إليه الملفات والنسخ الاحتياطية.")
        } else if (uri != null) {
            onMessage("تعذر ربط المجلد، اختر مجلدًا داخل Google Drive.")
        }
    }

    PageColumn {
        Header("الإعدادات", "بيانات المكتب والنسخ الاحتياطي", onBack)

        AccountEditor(repository, data.profile, onRefresh, onMessage)

        SectionTitle("Google Drive / Gmail")
        Card(colors = CardDefaults.cardColors(containerColor = SurfaceLight), shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, Gold.copy(alpha = 0.35f))) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("ربط Google Drive الخاص بمدير النظام", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Start)
                Text("اربط مجلدًا داخل Google Drive مرة واحدة، وستُحفظ فيه نسخة من كل ملف PDF أو صورة ونسخة احتياطية كاملة من بيانات المكتب.", color = Muted, fontSize = 10.sp, lineHeight = 17.sp, textAlign = TextAlign.Start)

                if (driveLinked) {
                    Text("المجلد المرتبط: ${driveFolderName.ifBlank { "Google Drive" }}", color = Mint, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Start)
                } else {
                    Text("لم يتم ربط Drive بعد.", color = Color(0xFFE0B15A), fontSize = 10.sp, textAlign = TextAlign.Start)
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondaryButton(if (driveLinked) "تغيير المجلد" else "ربط مجلد Google Drive", modifier = Modifier.weight(1f)) {
                        pickDriveFolder.launch(null)
                    }
                    if (driveLinked) {
                        OutlinedButton(
                            onClick = {
                                DriveVault.disconnect(context)
                                driveLinked = false
                                driveFolderName = ""
                                onMessage("تم فصل Google Drive.")
                            },
                            modifier = Modifier.weight(1f).height(46.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Danger),
                            shape = RoundedCornerShape(13.dp)
                        ) { Text("فصل المجلد", fontWeight = FontWeight.Bold) }
                    }
                }

                PrimaryButton(if (uploading) "جارٍ الرفع..." else "نسخ احتياطي كامل إلى Drive", enabled = driveLinked && !uploading) {
                    uploading = true
                    scope.launch {
                        runCatching { repository.buildBackup() }
                            .onSuccess { json ->
                                val name = "najjarlaw-backup-${System.currentTimeMillis()}.json"
                                if (DriveVault.save(context, name, "application/json", json.toByteArray(Charsets.UTF_8))) {
                                    onMessage("تم حفظ النسخة الاحتياطية في Google Drive.")
                                } else {
                                    onMessage("تعذر الحفظ في Drive، أعد ربط المجلد وحاول مرة أخرى.")
                                }
                            }
                            .onFailure { onMessage(friendlyError(it)) }
                        uploading = false
                    }
                }

                SecondaryButton(if (uploading) "جارٍ رفع الملفات..." else "رفع جميع الملفات إلى Drive", enabled = driveLinked && !uploading) {
                    uploading = true
                    scope.launch {
                        var saved = 0
                        var failed = 0
                        val docs = data.documents.filter { !it.storagePath.isNullOrBlank() }
                        docs.forEach { doc ->
                            runCatching {
                                val bytes = repository.downloadFile(doc.storagePath!!)
                                val name = doc.fileName ?: (doc.title + extensionFor(doc.mimeType))
                                DriveVault.save(context, name, doc.mimeType ?: "application/octet-stream", bytes)
                            }.onSuccess { if (it) saved++ else failed++ }
                                .onFailure { failed++ }
                        }
                        val invoices = data.invoices.filter { !it.attachmentPath.isNullOrBlank() }
                        invoices.forEach { invoice ->
                            runCatching {
                                val bytes = repository.downloadFile(invoice.attachmentPath!!)
                                val name = invoice.attachmentName ?: ("invoice-${invoice.invoiceNumber}.pdf")
                                DriveVault.save(context, name, invoice.attachmentMime ?: "application/pdf", bytes)
                            }.onSuccess { if (it) saved++ else failed++ }
                                .onFailure { failed++ }
                        }
                        if (saved == 0 && failed == 0) onMessage("لا توجد ملفات مرفوعة بعد.") else onMessage("تم رفع $saved ملف إلى Drive${if (failed > 0) " وتعذر رفع $failed" else ""}.")
                        uploading = false
                    }
                }

                HorizontalDivider(color = Border)

                Text("بيانات جيميل مدير النظام", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Start)
                Text("تُستخدم لإرسال النسخ الاحتياطية إلى بريد المدير، وتُخزَّن في قاعدة البيانات بصلاحية مدير النظام فقط.", color = Muted, fontSize = 10.sp, lineHeight = 17.sp, textAlign = TextAlign.Start)
                AppField(gEmail, { gEmail = it }, "عنوان Gmail", KeyboardType.Email)
                AppField(gPass, { gPass = it }, "كلمة مرور التطبيق (App Password)", KeyboardType.Password)
                PrimaryButton(if (!loaded) "..." else "حفظ بيانات Google") {
                    scope.launch {
                        runCatching { repository.saveSetting("google_drive", JSONObject().put("email", gEmail.trim()).put("app_password", gPass.trim())) }
                            .onSuccess { onMessage("تم حفظ بيانات Google.") }
                            .onFailure { onMessage(friendlyError(it)) }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondaryButton("نسخة عبر تطبيق Drive", modifier = Modifier.weight(1f)) {
                        scope.launch {
                            runCatching { repository.buildBackup() }
                                .onSuccess { backupJson = it; createBackup.launch("najjarlaw-backup.json") }
                                .onFailure { onMessage(friendlyError(it)) }
                        }
                    }
                    SecondaryButton("إرسال للبريد", modifier = Modifier.weight(1f)) {
                        scope.launch {
                            runCatching { repository.buildBackup() }
                                .onSuccess { json ->
                                    runCatching { shareBackup(context, json, gEmail) }
                                        .onFailure { onMessage("تعذر فتح تطبيق البريد.") }
                                }
                                .onFailure { onMessage(friendlyError(it)) }
                        }
                    }
                }
            }
        }

        SectionTitle("تخزين الملفات")
        Card(colors = CardDefaults.cardColors(containerColor = Surface), shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, Border)) {
            Text("جميع ملفات PDF والصور تُرفع إلى تخزين Supabase الخاص بالمكتب (bucket: documents) ويُحفظ نسخة منها في مجلد Google Drive المرتبط إن كان مفعّلًا، مع ارتباطها بالموكل والقضية والفاتورة.", color = Color(0xFFB7B9C0), fontSize = 11.sp, lineHeight = 18.sp, modifier = Modifier.fillMaxWidth().padding(14.dp), textAlign = TextAlign.Start)
        }
    }
}

@Composable
private fun ClientProfileScreen(
    repository: LawRepository,
    data: PortalData,
    onRefresh: () -> Unit,
    onMessage: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val profile = data.profile
    val total = data.invoices.sumOf { it.total }
    val paid = data.invoices.sumOf { it.paid }
    val remaining = (total - paid).coerceAtLeast(0.0)

    PageColumn {
        Header("حسابي", "بياناتي وإشعاراتي")
        Card(colors = CardDefaults.cardColors(containerColor = SurfaceLight), shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, Border)) {
            Row(Modifier.fillMaxWidth().padding(17.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(56.dp).background(Gold.copy(alpha = 0.16f), CircleShape), contentAlignment = Alignment.Center) {
                    Text(profile?.fullName?.firstOrNull()?.toString() ?: "م", color = Gold, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                    Text(profile?.fullName?.ifBlank { profile.username.orEmpty() } ?: "مستخدم", color = Cream, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Start)
                    Text(profile?.phone ?: profile?.username ?: "—", color = Muted, fontSize = 11.sp, textAlign = TextAlign.Start)
                }
            }
        }

        AccountEditor(repository, profile, onRefresh, onMessage)

        SectionTitle("الملف المالي")
        Card(colors = CardDefaults.cardColors(containerColor = GoldSoft), shape = RoundedCornerShape(18.dp)) {
            Row(Modifier.fillMaxWidth().padding(15.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                FinanceStat("المتبقي", money(remaining))
                FinanceStat("المدفوع", money(paid))
                FinanceStat("الإجمالي", money(total))
            }
        }
        if (data.invoices.isEmpty()) EmptyState("لا توجد فواتير بعد.") else data.invoices.forEach { InvoiceCard(repository, it, false, onMessage) {} }

        SectionTitle("الإشعارات")
        if (data.notifications.isEmpty()) {
            EmptyState("لا توجد إشعارات.")
        } else {
            data.notifications.take(12).forEach { n ->
                Card(colors = CardDefaults.cardColors(containerColor = Surface), shape = RoundedCornerShape(13.dp), border = BorderStroke(1.dp, Border)) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(n.title, color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Start)
                        if (!n.body.isNullOrBlank()) Text(n.body, color = Cream, fontSize = 11.sp, textAlign = TextAlign.Start)
                        Text(shortDate(n.createdAt), color = Muted, fontSize = 9.sp, textAlign = TextAlign.Start)
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        OutlinedButton(
            onClick = onSignOut,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Danger),
            shape = RoundedCornerShape(14.dp)
        ) { Text("تسجيل الخروج", fontWeight = FontWeight.Bold) }
    }
}

@Composable
private fun AccountEditor(
    repository: LawRepository,
    profile: Profile?,
    onRefresh: () -> Unit,
    onMessage: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var showEdit by remember { mutableStateOf(false) }
    var name by remember(profile?.fullName) { mutableStateOf(profile?.fullName.orEmpty()) }
    var username by remember(profile?.username) { mutableStateOf(profile?.username.orEmpty()) }
    var phone by remember(profile?.phone) { mutableStateOf(profile?.phone.orEmpty()) }
    var newPassword by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth().clickable { showEdit = !showEdit },
        colors = CardDefaults.cardColors(containerColor = Color(0xFF17191E)),
        shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, Border)
    ) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (showEdit) "▾" else "‹", color = Gold, fontSize = 22.sp)
            Spacer(Modifier.weight(1f))
            Text("بياناتي وتغيير كلمة المرور", color = Cream, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }

    if (showEdit) {
        InputCard {
            AppField(name, { name = it }, "الاسم")
            AppField(username, { username = it }, "اسم المستخدم")
            AppField(phone, { phone = it }, "رقم الجوال", KeyboardType.Phone)
            PrimaryButton(if (busy) "..." else "حفظ البيانات", enabled = !busy) {
                busy = true
                scope.launch {
                    runCatching { repository.updateMyProfile(name, username, phone) }
                        .onSuccess { onMessage("تم حفظ البيانات."); onRefresh() }
                        .onFailure { onMessage(friendlyError(it)) }
                    busy = false
                }
            }
            Spacer(Modifier.height(4.dp))
            AppField(newPassword, { newPassword = it }, "كلمة المرور الجديدة", KeyboardType.Password)
            SecondaryButton("تغيير كلمة المرور", enabled = newPassword.isNotBlank()) {
                if (newPassword.length < 6) {
                    onMessage("كلمة المرور يجب أن تكون 6 أحرف على الأقل.")
                } else {
                    scope.launch {
                        runCatching { repository.updatePassword(newPassword) }
                            .onSuccess { onMessage("تم تحديث كلمة المرور."); newPassword = "" }
                            .onFailure { onMessage(friendlyError(it)) }
                    }
                }
            }
        }
    }
}

// ============================================================
//  Helpers
// ============================================================
private fun firstName(profile: Profile?): String =
    profile?.fullName?.trim()?.split(" ")?.firstOrNull()?.ifBlank { null }
        ?: profile?.username?.takeIf { it.isNotBlank() }
        ?: "مستخدم"

private fun friendlyError(error: Throwable): String {
    val message = error.message.orEmpty()
    return when {
        message.contains("IDENTIFIER_NOT_FOUND") -> "لا يوجد حساب بهذا رقم الجوال أو اسم المستخدم."
        message.contains("USERNAME_TAKEN") -> "اسم المستخدم مستخدم بالفعل."
        message.contains("PHONE_TAKEN") -> "رقم الجوال مسجّل بالفعل."
        message.contains("IDENTIFIER_TAKEN") -> "اسم المستخدم أو رقم الجوال مسجّل مسبقًا."
        message.contains("USERNAME_NUMERIC") -> "لا يمكن أن يكون اسم المستخدم أرقامًا فقط."
        message.contains("USERNAME_INVALID") -> "اسم المستخدم يجب أن يكون بين 3 و40 حرفًا."
        message.contains("PHONE_INVALID") -> "رقم الجوال غير صالح."
        message.contains("PASSWORD_TOO_SHORT") -> "كلمة المرور يجب أن تكون 6 أحرف على الأقل."
        message.contains("CLIENT_REQUIRED") -> "اختر الموكل أولًا."
        message.contains("NOT_ADMIN") -> "هذه العملية متاحة لمدير النظام فقط."
        message.contains("CANNOT_MODIFY_SELF") -> "لا يمكنك تعديل حسابك من هنا."
        message.contains("CANNOT_DELETE_SELF") -> "لا يمكنك حذف حسابك الخاص."
        message.contains("CANNOT_DELETE_ADMIN") -> "لا يمكن حذف حساب مدير النظام."
        message.contains("USER_HAS_RECORDS") -> "لا يمكن الحذف لوجود قضايا أو مستندات أو فواتير مرتبطة."
        message.contains("USER_NOT_FOUND") -> "المستخدم غير موجود."
        message.contains("INVALID_STATUS") -> "حالة غير صالحة."
        message.contains("INVOICE_NOT_FOUND") -> "الفاتورة غير موجودة."
        message.contains("INVALID_AMOUNT") -> "المبلغ غير صالح."
        message.contains("Invalid login credentials", true) -> "رقم الجوال/اسم المستخدم أو كلمة المرور غير صحيحة."
        message.contains("already registered", true) -> "هذا الحساب مسجّل مسبقًا."
        message.contains("Password should be", true) -> "كلمة المرور ضعيفة (6 أحرف على الأقل)."
        message.contains("row-level security", true) -> "ليست لديك صلاحية لهذه العملية."
        message.contains("permission denied", true) -> "ليست لديك صلاحية لهذه العملية."
        message.contains("duplicate key", true) -> "توجد قيمة مكررة (رقم قضية أو فاتورة أو مستخدم)."
        message.contains("JWT", true) -> "انتهت الجلسة، أعد تسجيل الدخول."
        message.startsWith("Supabase [401]") -> "انتهت الجلسة، أعد تسجيل الدخول."
        else -> message.ifBlank { "تعذر تنفيذ العملية." }.take(200)
    }
}

private fun roleLabel(role: String): String = when (role) {
    "admin" -> "مدير النظام"
    "lawyer", "assistant" -> "فريق المكتب"
    else -> "موكل"
}

private fun statusLabel(status: String): String = when (status) {
    "active" -> "نشطة"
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
    "postponed" -> "مؤجلة"
    "completed" -> "مكتملة"
    "requested" -> "مطلوبة"
    "confirmed" -> "مؤكدة"
    "approved" -> "معتمد"
    "rejected" -> "مرفوض"
    else -> status
}

private fun caseTypeLabel(type: String): String = when (type) {
    "commercial" -> "تجارية"
    "civil" -> "مدنية"
    "criminal" -> "جزائية"
    "family" -> "أحوال شخصية"
    "labor" -> "عمالية"
    "administrative" -> "إدارية"
    else -> "أخرى"
}

private fun categoryLabel(category: String): String = when (category) {
    "power_of_attorney" -> "توكيل"
    "contract" -> "عقد"
    "memo" -> "مذكرة"
    "notice" -> "إنذار"
    "judgment" -> "حكم"
    "evidence" -> "دليل"
    "invoice" -> "فاتورة"
    else -> "أخرى"
}

private fun modeLabel(mode: String): String = when (mode) {
    "in_person" -> "حضورية"
    "video" -> "مرئية"
    else -> "مكتوبة"
}

private fun Int.twoDigits(): String = toString().padStart(2, '0')

private fun splitDate(iso: String): Triple<String, String, String> {
    val parts = iso.take(10).split("-")
    val day = parts.getOrNull(2)?.toIntOrNull()?.toString() ?: "—"
    val month = monthName(parts.getOrNull(1)?.toIntOrNull() ?: 0)
    val time = if (iso.contains("T")) iso.substringAfter('T').take(5).ifBlank { "—" } else "—"
    return Triple(day, month, time)
}

private fun monthName(month: Int): String = listOf(
    "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
    "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
).getOrElse(month - 1) { "" }

private fun shortDate(iso: String): String = if (iso.length >= 10) iso.take(10) else "—"

private fun fileType(mimeType: String?): String =
    when {
        mimeType == null -> "FILE"
        mimeType.contains("pdf", true) -> "PDF"
        mimeType.startsWith("image/") -> "IMG"
        else -> mimeType.substringAfterLast('/').uppercase(Locale.US)
    }

private fun formatSize(bytes: Long): String = when {
    bytes <= 0 -> "—"
    bytes >= 1_048_576 -> String.format(Locale.US, "%.1f MB", bytes / 1_048_576.0)
    bytes >= 1024 -> String.format(Locale.US, "%d KB", bytes / 1024)
    else -> "$bytes B"
}

private fun money(value: Double): String =
    java.text.NumberFormat.getNumberInstance(Locale.US).apply { maximumFractionDigits = 0 }.format(value)

private suspend fun readPickedFile(context: Context, uri: Uri): PickedFile = withContext(Dispatchers.IO) {
    val resolver = context.contentResolver
    var name = "ملف"
    var size = 0L
    runCatching {
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIndex >= 0) name = cursor.getString(nameIndex) ?: name
                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) size = cursor.getLong(sizeIndex)
            }
        }
    }
    val mime = resolver.getType(uri) ?: "application/octet-stream"
    val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
    if (bytes.isEmpty()) throw IllegalStateException("الملف فارغ أو غير قابل للقراءة.")
    if (bytes.size > 45 * 1024 * 1024) throw IllegalStateException("حجم الملف أكبر من 45 ميجابايت.")
    PickedFile(bytes = bytes, name = name, mimeType = mime, size = if (size > 0) size else bytes.size.toLong())
}

private fun normalizePhone(phone: String): String {
    val trimmed = phone.trim()
    val digits = trimmed.filter { it.isDigit() || (it == '+' && trimmed.startsWith("+")) }
    return digits
}

private fun sendSms(phone: String, message: String): Boolean = try {
    val normalized = normalizePhone(phone)
    if (normalized.length < 7) {
        false
    } else {
        val sms = SmsManager.getDefault()
        val parts = sms.divideMessage(message)
        if (parts.size > 1) {
            sms.sendMultipartTextMessage(normalized, null, parts, null, null)
        } else {
            sms.sendTextMessage(normalized, null, message, null, null)
        }
        true
    }
} catch (e: Exception) {
    false
}

private fun shareBackup(context: Context, json: String, email: String) {
    val dir = File(context.cacheDir, "backups").apply { mkdirs() }
    val file = File(dir, "najjarlaw-backup.json")
    file.writeText(json, Charsets.UTF_8)
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/json"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "نسخة احتياطية — مكتب المحامي د.عبدالناصر النجار")
        if (email.isNotBlank()) putExtra(Intent.EXTRA_EMAIL, arrayOf(email))
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "إرسال النسخة الاحتياطية").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

/**
 * Minimal Google Drive bridge built on the Storage Access Framework.
 *
 * The administrator picks a Google Drive folder once; its tree URI is persisted
 * and every PDF/image plus the full JSON backup can then be written straight
 * into that folder through the Drive document provider.
 */
private object DriveVault {
    private const val PREFS = "najjarlaw_drive"
    private const val KEY_TREE = "tree_uri"
    private const val KEY_NAME = "folder_name"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isLinked(context: Context): Boolean = treeUri(context) != null

    fun treeUri(context: Context): Uri? =
        prefs(context).getString(KEY_TREE, null)?.takeIf { it.isNotBlank() }?.let(Uri::parse)

    fun folderName(context: Context): String =
        prefs(context).getString(KEY_NAME, "").orEmpty()

    fun connect(context: Context, uri: Uri): Boolean = runCatching {
        context.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        )
        prefs(context).edit()
            .putString(KEY_TREE, uri.toString())
            .putString(KEY_NAME, uri.lastPathSegment?.substringAfterLast(':')?.substringAfterLast('/').orEmpty())
            .apply()
        true
    }.getOrDefault(false)

    fun disconnect(context: Context) {
        val uri = treeUri(context)
        if (uri != null) {
            runCatching {
                context.contentResolver.releasePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
        }
        prefs(context).edit().remove(KEY_TREE).remove(KEY_NAME).apply()
    }

    /** Writes [bytes] as a new file inside the linked Drive folder. */
    fun save(context: Context, name: String, mimeType: String, bytes: ByteArray): Boolean = runCatching {
        val tree = treeUri(context) ?: return false
        val resolver = context.contentResolver
        val parent = DocumentsContract.buildDocumentUriUsingTree(
            tree,
            DocumentsContract.getTreeDocumentId(tree)
        )
        val safeMime = mimeType.ifBlank { "application/octet-stream" }
        val docUri = DocumentsContract.createDocument(resolver, parent, safeMime, safeFileName(name, safeMime))
            ?: return false
        resolver.openOutputStream(docUri)?.use { it.write(bytes) } ?: return false
        true
    }.getOrDefault(false)

    private fun safeFileName(name: String, mimeType: String): String {
        val cleaned = name.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim().ifBlank { "file" }
        if (cleaned.contains('.')) return cleaned
        return cleaned + extensionFor(mimeType)
    }
}

private fun extensionFor(mimeType: String?): String = when {
    mimeType == null -> ""
    mimeType.contains("pdf", true) -> ".pdf"
    mimeType.contains("jpeg", true) || mimeType.contains("jpg", true) -> ".jpg"
    mimeType.contains("png", true) -> ".png"
    mimeType.contains("word", true) -> ".docx"
    mimeType.contains("json", true) -> ".json"
    else -> ""
}
