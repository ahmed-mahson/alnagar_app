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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
        )
    ) {
        if (session == null) {
            AuthScreen(
                client = client,
                onAuthenticated = { session = it }
            )
        } else {
            NajjarLawApp(
                repository = repository,
                userEmail = session?.email.orEmpty(),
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

@Composable
private fun AuthScreen(client: SupabaseClient, onAuthenticated: (SupabaseSession) -> Unit) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var isSignUp by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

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
                "مكتب المحامي الدكتور عبدالناصر النجار",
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
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = "الاسم الكامل",
                    keyboardType = KeyboardType.Text
                )
                Spacer(Modifier.height(10.dp))
            }
            AuthField(
                value = email,
                onValueChange = { email = it },
                label = "البريد الإلكتروني",
                keyboardType = KeyboardType.Email
            )
            Spacer(Modifier.height(10.dp))
            AuthField(
                value = password,
                onValueChange = { password = it },
                label = "كلمة المرور",
                keyboardType = KeyboardType.Password,
                isPassword = true
            )

            if (error != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    error!!,
                    color = Color(0xFFFF8A80),
                    fontSize = 12.sp,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.End
                )
            }

            Spacer(Modifier.height(18.dp))
            Button(
                onClick = {
                    scope.launch {
                        loading = true
                        error = null
                        try {
                            if (isSignUp) {
                                val created = client.signUp(email.trim(), password, fullName.trim())
                                if (created != null) {
                                    onAuthenticated(created)
                                } else {
                                    error = "تم إنشاء الحساب. راجع بريدك الإلكتروني لتأكيد الحساب ثم سجّل الدخول."
                                }
                            } else {
                                onAuthenticated(client.signIn(email.trim(), password))
                            }
                        } catch (e: Exception) {
                            error = friendlyAuthError(e)
                        } finally {
                            loading = false
                        }
                    }
                },
                enabled = !loading && email.isNotBlank() && password.length >= 6,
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
            }) {
                Text(
                    if (isSignUp) "لدي حساب بالفعل" else "إنشاء حساب جديد",
                    color = Gold,
                    fontSize = 12.sp
                )
            }
            Text(
                "بياناتك محمية بسياسات وصول Supabase (RLS).",
                color = Color(0xFF85878E),
                fontSize = 10.sp,
                textAlign = TextAlign.Center
            )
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
        message.contains("Invalid login credentials", ignoreCase = true) ->
            "بيانات الدخول غير صحيحة."
        message.contains("already registered", ignoreCase = true) ->
            "هذا البريد الإلكتروني مسجّل مسبقًا."
        message.contains("Password should be", ignoreCase = true) ->
            "كلمة المرور ضعيفة (6 أحرف على الأقل)."
        message.contains("Email not confirmed", ignoreCase = true) ->
            "فعّل بريدك الإلكتروني أولًا ثم سجّل الدخول."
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
    userEmail: String,
    onSignOut: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(Tab.Home) }
    var data by remember { mutableStateOf(PortalData.Empty) }
    var loading by remember { mutableStateOf(true) }
    var syncError by remember { mutableStateOf<String?>(null) }
    var bookingMessage by remember { mutableStateOf<String?>(null) }
    val isWide = LocalConfiguration.current.screenWidthDp >= 600
    val scope = rememberCoroutineScope()
    val displayCases = if (data.connected) data.cases else demoCases
    val displayHearings = if (data.connected) data.hearings else demoHearings
    val displayDocuments = if (data.connected) data.documents else demoDocuments

    LaunchedEffect(repository) {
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
                Tab.Cases -> CasesScreen(cases = displayCases)
                Tab.Calendar -> CalendarScreen(hearings = displayHearings)
                Tab.Documents -> DocumentsScreen(documents = displayDocuments)
                Tab.Profile -> ProfileScreen(
                    profile = data.profile,
                    invoices = data.invoices,
                    email = userEmail,
                    bookingMessage = bookingMessage,
                    onBookConsultation = { type ->
                        scope.launch {
                            val submitted = runCatching {
                                repository.requestConsultation(
                                    mode = consultationMode(type),
                                    subject = "استشارة $type",
                                    details = ""
                                )
                            }.getOrDefault(false)
                            bookingMessage = if (submitted) {
                                "تم إرسال طلب الاستشارة بنجاح."
                            } else {
                                "تعذر إرسال الطلب. تأكد من تسجيل الدخول وتطبيق مخطط قاعدة البيانات."
                            }
                        }
                    },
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
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.End
    ) {
        Column(horizontalAlignment = Alignment.End, modifier = Modifier.weight(1f)) {
            if (subtitle != null) {
                Text(subtitle, color = Color(0xFF9C9DA4), fontSize = 11.sp)
            }
            Text(title, color = Cream, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        }
        Spacer(Modifier.width(10.dp))
        Image(
            painter = painterResource(R.drawable.logo),
            contentDescription = "شعار المكتب",
            modifier = Modifier.size(48.dp)
        )
    }
}

@Composable
private fun HomeScreen(
    data: PortalData,
    loading: Boolean,
    syncError: String?,
    onNavigate: (Tab) -> Unit
) {
    val cases = if (data.connected) data.cases else demoCases
    val hearings = if (data.connected) data.hearings else demoHearings
    val documents = if (data.connected) data.documents else demoDocuments
    val activeCases = cases.count { it.status != "closed" && it.status != "archived" }

    PageColumn {
        Header(
            "مكتب المحامي الدكتور عبدالناصر النجار",
            when {
                loading -> "بوابة الموكل · جارٍ المزامنة"
                data.connected -> "بوابة الموكل · متصل"
                else -> "بوابة الموكل · وضع العرض التجريبي"
            }
        )

        ConnectionNote(loading = loading, connected = data.connected, error = syncError)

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
                Spacer(Modifier.width(8.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        "مساء الخير، ${firstName(data.profile)}",
                        color = Gold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "ملفك القانوني\nفي مكان واحد",
                        color = Color(0xFFFCF8F0),
                        fontSize = 25.sp,
                        lineHeight = 32.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.End
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "تابع خطوتك القادمة بثقة واطّلع على مستجدات قضاياك.",
                        color = Color(0xFFA8A9AF),
                        fontSize = 12.sp,
                        lineHeight = 19.sp,
                        textAlign = TextAlign.End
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
        NextHearingCard(hearing = hearings.firstOrNull()) { onNavigate(Tab.Calendar) }

        SectionTitle("قضاياي", "عرض الكل") { onNavigate(Tab.Cases) }
        cases.take(2).forEach { case ->
            CaseRow(
                title = case.title,
                number = case.caseNumber,
                status = statusLabel(case.status),
                accent = if (case.status == "active") Gold else Mint
            )
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF17191E)),
            shape = RoundedCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF272930))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                Column(horizontalAlignment = Alignment.End, modifier = Modifier.weight(1f)) {
                    Text(
                        "بياناتك محفوظة بأمان",
                        color = Color(0xFFD9D5CB),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "نستخدم تشفيرًا وسياسات RLS لحماية ملفاتك ومستنداتك القانونية.",
                        color = Color(0xFF7F8188),
                        fontSize = 10.sp
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text("⌾", color = Gold, fontSize = 22.sp)
            }
        }
    }
}

@Composable
private fun ConnectionNote(loading: Boolean, connected: Boolean, error: String?) {
    val color = when {
        loading -> Gold
        connected -> Mint
        else -> Color(0xFFE0B15A)
    }
    val text = when {
        loading -> "جارٍ تحميل بياناتك من Supabase..."
        connected -> "متصل بقاعدة البيانات — يتم تحديث بياناتك تلقائيًا."
        else -> "وضع العرض التجريبي — لم يتم العثور على الجداول بعد. نفّذ ملف SQL الخاص بـ Supabase لتفعيل المزامنة."
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF17191E)),
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF272930))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End
        ) {
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                Text(text, color = Color(0xFFD9D5CB), fontSize = 11.sp, textAlign = TextAlign.End)
                if (!loading && !connected && !error.isNullOrBlank()) {
                    Text(
                        error.take(140),
                        color = Color(0xFF7F8188),
                        fontSize = 9.sp,
                        textAlign = TextAlign.End
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Text("●", color = color, fontSize = 14.sp)
        }
    }
}

@Composable
private fun SectionTitle(title: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (action != null) {
            Text(
                action,
                color = Gold,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { onAction?.invoke() }
            )
        } else {
            Spacer(Modifier.width(1.dp))
        }
        Text(title, color = Cream, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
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
            horizontalAlignment = Alignment.End
        ) {
            Text(icon, color = Gold, fontSize = 23.sp)
            Text(label, color = Color(0xFFEAE6DD), fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun NextHearingCard(hearing: HearingRecord?, onClick: () -> Unit) {
    val (day, month, time) = splitDate(hearing?.scheduledAt ?: "2026-12-13T10:30:00")
    val title = hearing?.caseTitle ?: hearing?.purpose ?: "جلسة نظر — دعوى تجارية"
    val place = hearing?.courtroom ?: "محكمة جنوب القاهرة"

    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = GoldSoft),
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            modifier = Modifier.padding(15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End
        ) {
            Text("‹", color = Color(0xFF8F7131), fontSize = 26.sp)
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                Text(
                    title,
                    color = Color(0xFF1C1B18),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text("$place · $time", color = Color(0xFF655331), fontSize = 11.sp)
                Spacer(Modifier.height(8.dp))
                Text(
                    if (hearing == null) "  بعد 8 أيام  " else "  جلسة قادمة  ",
                    color = Color(0xFF72500B),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.background(Color(0xFFF1DCA8), RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Spacer(Modifier.width(13.dp))
            Column(
                modifier = Modifier.size(58.dp, 67.dp)
                    .background(Color(0xFF17191E), RoundedCornerShape(14.dp)),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(day, color = Color(0xFFF8E6B8), fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
                Text(month, color = Color(0xFFB7A878), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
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
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End
        ) {
            Column(horizontalAlignment = Alignment.Start) {
                Text(status, color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text("‹", color = accent, fontSize = 22.sp)
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                Text(title, color = Cream, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("رقم الملف $number", color = Color(0xFF8E9097), fontSize = 11.sp)
            }
            Spacer(Modifier.width(10.dp))
            Spacer(
                Modifier.width(4.dp).height(43.dp)
                    .background(accent, RoundedCornerShape(3.dp))
            )
        }
    }
}

@Composable
private fun CasesScreen(cases: List<CaseRecord>) {
    PageColumn {
        Header("قضاياي", "سجل القضايا وحالتها")
        SummaryBanner(cases.size.twoDigits(), "قضايا نشطة", "آخر تحديث اليوم")

        if (cases.isEmpty()) {
            EmptyState("لا توجد قضايا مسجلة حتى الآن. ستظهر قضاياك هنا بعد إضافتها من المكتب.")
        }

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
    Card(
        colors = CardDefaults.cardColors(containerColor = Surface),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Border)
    ) {
        Text(
            message,
            color = Color(0xFF9A9CA3),
            fontSize = 12.sp,
            lineHeight = 19.sp,
            textAlign = TextAlign.End,
            modifier = Modifier.fillMaxWidth().padding(16.dp)
        )
    }
}

@Composable
private fun SummaryBanner(value: String, title: String, subtitle: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceLight),
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Border)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End
        ) {
            Column(horizontalAlignment = Alignment.End, modifier = Modifier.weight(1f)) {
                Text(title, color = Cream, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                Text(subtitle, color = Color(0xFF85878E), fontSize = 11.sp)
            }
            Spacer(Modifier.width(12.dp))
            Text(value, color = Gold, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun CaseDetailCard(
    title: String,
    number: String,
    court: String,
    status: String,
    progress: Float,
    accent: Color
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Surface),
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Border)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.End
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    status,
                    color = accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.background(accent.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                )
                Text(title, color = Cream, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            }
            Spacer(Modifier.height(10.dp))
            Text("رقم الملف: $number", color = Color(0xFF9A9CA3), fontSize = 12.sp)
            Text(court, color = Color(0xFF777983), fontSize = 11.sp)
            Spacer(Modifier.height(14.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(5.dp),
                color = accent,
                trackColor = Color(0xFF34363D)
            )
        }
    }
}

@Composable
private fun CalendarScreen(hearings: List<HearingRecord>) {
    PageColumn {
        Header("التقويم القضائي", "ديسمبر 2026")

        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceLight),
            shape = RoundedCornerShape(22.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Border)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    listOf("س", "ح", "ن", "ث", "ر", "خ", "ج").forEach {
                        Text(it, color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(14.dp))
                val days = listOf(
                    "", "", "1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11", "12",
                    "13", "14", "15", "16", "17", "18", "19", "20", "21", "22", "23", "24",
                    "25", "26", "27", "28", "29", "30", "31"
                )
                days.chunked(7).forEach { week ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        week.forEach { day ->
                            Box(
                                modifier = Modifier.size(38.dp).then(
                                    if (day == "13") Modifier.background(Gold, CircleShape) else Modifier
                                ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    day,
                                    color = if (day == "13") Background else Cream,
                                    fontSize = 12.sp,
                                    fontWeight = if (day == "13") FontWeight.ExtraBold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
        }

        SectionTitle("جلسات هذا الأسبوع")
        if (hearings.isEmpty()) {
            EmptyState("لا توجد جلسات قادمة حاليًا. سيظهر التقويم هنا عند جدولة جلسات جديدة.")
        }
        hearings.take(6).forEach { hearing ->
            val (day, month, time) = splitDate(hearing.scheduledAt)
            HearingItem(
                day = day,
                month = month,
                title = hearing.caseTitle ?: hearing.purpose ?: "جلسة",
                time = time
            )
        }
    }
}

@Composable
private fun HearingItem(day: String, month: String, title: String, time: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Surface),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Border)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End
        ) {
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                Text(title, color = Cream, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(time, color = Color(0xFF91939A), fontSize = 11.sp)
            }
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier.size(54.dp, 58.dp)
                    .background(GoldSoft, RoundedCornerShape(12.dp)),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(day, color = Background, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                Text(month, color = Color(0xFF655331), fontSize = 9.sp)
            }
        }
    }
}

@Composable
private fun DocumentsScreen(documents: List<DocumentRecord>) {
    PageColumn {
        Header("المستندات", "الأرشيف الإلكتروني")
        SummaryBanner(documents.size.twoDigits(), "مستندات محفوظة", "وكالات وعقود ومذكرات")

        SectionTitle("المستندات الأخيرة")
        if (documents.isEmpty()) {
            EmptyState("لا توجد مستندات محفوظة حتى الآن. سيظهر أرشيفك هنا بعد رفع المستندات.")
        }
        documents.forEach { document ->
            DocumentItem(
                title = document.title,
                details = "${fileType(document.mimeType)} · ${formatSize(document.sizeBytes)}",
                date = shortDate(document.createdAt)
            )
        }
    }
}

@Composable
private fun DocumentItem(title: String, details: String, date: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Surface),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Border)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End
        ) {
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                Text(title, color = Cream, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(details, color = Color(0xFF85878E), fontSize = 11.sp)
            }
            Spacer(Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "PDF",
                    color = Gold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.background(Gold.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 7.dp, vertical = 5.dp)
                )
                Text(date, color = Color(0xFF777983), fontSize = 9.sp)
            }
        }
    }
}

@Composable
private fun ProfileScreen(
    profile: Profile?,
    invoices: List<InvoiceRecord>,
    email: String,
    bookingMessage: String?,
    onBookConsultation: (String) -> Unit,
    onSignOut: () -> Unit
) {
    var consultationType by remember { mutableStateOf("حضورية") }
    val displayName = profile?.fullName?.takeIf { it.isNotBlank() } ?: "أحمد محمد علي"
    val displayPhone = profile?.phone ?: email.ifBlank { "771 234 567" }
    val hasInvoices = invoices.isNotEmpty()
    val total = invoices.sumOf { it.total }
    val paid = invoices.sumOf { it.paid }
    val remaining = (total - paid).coerceAtLeast(0.0)

    PageColumn {
        Header("حسابي", "بيانات الموكل والاستشارات")

        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceLight),
            shape = RoundedCornerShape(22.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Border)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    Text(displayName, color = Cream, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                    Text(displayPhone, color = Color(0xFF999BA2), fontSize = 12.sp)
                }
                Spacer(Modifier.width(12.dp))
                Box(
                    modifier = Modifier.size(58.dp)
                        .background(Gold.copy(alpha = 0.16f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        displayName.firstOrNull()?.toString() ?: "أ",
                        color = Gold,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        SectionTitle("الملف المالي")
        Card(
            colors = CardDefaults.cardColors(containerColor = GoldSoft),
            shape = RoundedCornerShape(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                FinanceStat("المتبقي", if (hasInvoices) money(remaining) else "2,400")
                FinanceStat("المدفوع", if (hasInvoices) money(paid) else "7,600")
                FinanceStat("إجمالي الأتعاب", if (hasInvoices) money(total) else "10,000")
            }
        }

        SectionTitle("حجز استشارة")
        Text(
            "اختر نوع الاستشارة",
            color = Color(0xFFB3B4BA),
            fontSize = 12.sp,
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("حضورية", "مرئية", "مكتوبة").forEach { type ->
                val selected = consultationType == type
                Text(
                    type,
                    color = if (selected) Background else Cream,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                        .background(if (selected) Gold else Surface, RoundedCornerShape(12.dp))
                        .border(1.dp, if (selected) Gold else Border, RoundedCornerShape(12.dp))
                        .clickable { consultationType = type }
                        .padding(vertical = 12.dp)
                )
            }
        }
        Button(
            onClick = { onBookConsultation(consultationType) },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Background),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("متابعة حجز الاستشارة", fontWeight = FontWeight.ExtraBold)
        }
        if (bookingMessage != null) {
            Text(
                bookingMessage,
                color = if (bookingMessage.contains("تم")) Mint else Color(0xFFE0B15A),
                fontSize = 11.sp,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.End
            )
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF17191E)),
            shape = RoundedCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Border)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    Text(
                        "بياناتي وحماية الحساب",
                        color = Cream,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "الجلسة آمنة عبر Supabase Auth",
                        color = Color(0xFF85878E),
                        fontSize = 10.sp
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text("‹", color = Gold, fontSize = 24.sp)
            }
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

@Composable
private fun FinanceStat(title: String, amount: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(amount, color = Background, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
        Text(title, color = Color(0xFF655331), fontSize = 10.sp)
    }
}

private fun firstName(profile: Profile?): String =
    profile?.fullName?.trim()?.split(" ")?.firstOrNull()?.ifBlank { null } ?: "أحمد"

private fun consultationMode(type: String): String = when (type) {
    "حضورية" -> "in_person"
    "مرئية" -> "video"
    else -> "written"
}

private fun statusLabel(status: String): String = when (status) {
    "active" -> "قيد المتابعة"
    "pending" -> "جلسة قريبة"
    "on_hold" -> "موقوفة"
    "closed" -> "مغلقة"
    "appealed" -> "استئناف"
    "archived" -> "مؤرشفة"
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

private val demoCases = listOf(
    CaseRecord("demo-1", "2026/184", "دعوى تجارية", "active", "محكمة جنوب القاهرة", 68, null),
    CaseRecord("demo-2", "2026/097", "استئناف مدني", "pending", "محكمة الاستئناف", 45, null)
)

private val demoHearings = listOf(
    HearingRecord(
        "h1", null, "دعوى تجارية", "2026-12-13T10:30:00",
        "محكمة جنوب القاهرة", "نظر الدعوى", "scheduled"
    ),
    HearingRecord(
        "h2", null, "استئناف مدني", "2026-12-16T09:00:00",
        "محكمة الاستئناف", "جلسة استئناف", "scheduled"
    ),
    HearingRecord(
        "h3", null, "استشارة عقد", "2026-12-20T13:30:00",
        "مكتب المحامي", "استشارة", "scheduled"
    )
)

private val demoDocuments = listOf(
    DocumentRecord("d1", "وكالة قضائية", "power_of_attorney", "application/pdf", 2_400_000, false, "2026-12-05"),
    DocumentRecord("d2", "العقد التجاري", "contract", "application/pdf", 1_800_000, false, "2026-12-04"),
    DocumentRecord("d3", "المذكرة التمهيدية", "memo", "application/pdf", 3_100_000, false, "2026-12-12"),
    DocumentRecord("d4", "إشعار الجلسة", "notice", "application/pdf", 640_000, false, "2026-12-10")
)
