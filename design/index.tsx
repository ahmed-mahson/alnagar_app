import { useMemo, useState } from "react";
import { Image, Pressable, ScrollView, StyleSheet, Text, View } from "react-native";
import { useRouter } from "expo-router";
import { ScreenContainer } from "@/components/screen-container";

const logo = require("@/assets/images/najjarlaw-logo.png");

const cases = [
  { title: "دعوى تجارية", number: "2026/184", status: "قيد المتابعة", color: "#D9A441" },
  { title: "استئناف مدني", number: "2026/097", status: "جلسة قريبة", color: "#79B9A4" },
];

const quickActions = [
  { label: "قضاياي", icon: "⚖", route: "/cases" as const },
  { label: "المستندات", icon: "▤", route: "/documents" as const },
  { label: "احجز استشارة", icon: "＋", route: "/profile" as const },
];

export default function HomeScreen() {
  const router = useRouter();
  const [activeCase, setActiveCase] = useState(0);
  const nextHearing = useMemo(() => (activeCase === 0 ? "الأحد، 13 ديسمبر 2026" : "الأربعاء، 16 ديسمبر 2026"), [activeCase]);

  return (
    <ScreenContainer containerClassName="bg-[#101216]" safeAreaClassName="bg-[#101216]" edges={["top", "left", "right"]}>
      <ScrollView contentContainerStyle={styles.content} showsVerticalScrollIndicator={false}>
        <View style={styles.headerRow}>
          <View style={styles.brandLockup}>
            <Image source={logo} style={styles.headerLogo} resizeMode="contain" />
            <View>
              <Text style={styles.eyebrow}>مكتب المحامي الدكتور</Text>
              <Text style={styles.brandName}>عبدالناصر النجار</Text>
            </View>
          </View>
          <Pressable style={styles.bell} onPress={() => router.push("/calendar")}><Text style={styles.bellText}>♧</Text><View style={styles.notificationDot} /></Pressable>
        </View>

        <View style={styles.hero}>
          <View style={styles.heroCopy}>
            <Text style={styles.heroKicker}>مساء الخير، أحمد</Text>
            <Text style={styles.heroTitle}>ملفك القانوني{`\n`}في مكان واحد</Text>
            <Text style={styles.heroBody}>تابع خطوتك القادمة بثقة واطّلع على آخر مستجدات قضاياك.</Text>
          </View>
          <Image source={logo} style={styles.heroLogo} resizeMode="contain" />
        </View>

        <View style={styles.sectionHeader}><Text style={styles.sectionTitle}>نظرة سريعة</Text><Text style={styles.sectionLink}>هذا الشهر</Text></View>
        <View style={styles.statsRow}>
          <Stat value="02" label="قضايا نشطة" />
          <Stat value="01" label="جلسات قادمة" />
          <Stat value="06" label="مستندات محفوظة" />
        </View>

        <View style={styles.sectionHeader}><Text style={styles.sectionTitle}>الإجراءات السريعة</Text></View>
        <View style={styles.actionsRow}>{quickActions.map((action) => <Pressable key={action.label} style={({ pressed }) => [styles.actionCard, pressed && styles.pressed]} onPress={() => router.push(action.route)}><Text style={styles.actionIcon}>{action.icon}</Text><Text style={styles.actionLabel}>{action.label}</Text></Pressable>)}</View>

        <View style={styles.sectionHeader}><Text style={styles.sectionTitle}>أقرب جلسة</Text><Pressable onPress={() => router.push("/calendar")}><Text style={styles.sectionLink}>عرض التقويم</Text></Pressable></View>
        <Pressable style={({ pressed }) => [styles.hearingCard, pressed && styles.pressed]} onPress={() => router.push("/calendar")}>
          <View style={styles.dateBlock}><Text style={styles.dateDay}>13</Text><Text style={styles.dateMonth}>ديسمبر</Text></View>
          <View style={styles.hearingCopy}><Text style={styles.hearingTitle}>جلسة نظر — {cases[activeCase].title}</Text><Text style={styles.hearingMeta}>محكمة جنوب القاهرة · 10:30 صباحًا</Text><View style={styles.statusPill}><View style={styles.statusDot} /><Text style={styles.statusText}>بعد 8 أيام</Text></View></View>
          <Text style={styles.chevron}>‹</Text>
        </Pressable>
        <Text style={styles.helperText}>التاريخ التالي: {nextHearing}</Text>

        <View style={styles.sectionHeader}><Text style={styles.sectionTitle}>قضاياي</Text><Pressable onPress={() => router.push("/cases")}><Text style={styles.sectionLink}>عرض الكل</Text></Pressable></View>
        {cases.map((item, index) => <Pressable key={item.number} onPress={() => setActiveCase(index)} style={({ pressed }) => [styles.caseRow, activeCase === index && styles.caseRowActive, pressed && styles.pressed]}><View style={[styles.caseAccent, { backgroundColor: item.color }]} /><View style={styles.caseInfo}><Text style={styles.caseTitle}>{item.title}</Text><Text style={styles.caseNumber}>رقم الملف {item.number}</Text></View><View style={styles.caseStatus}><Text style={[styles.caseStatusText, { color: item.color }]}>{item.status}</Text><Text style={styles.chevron}>‹</Text></View></Pressable>)}

        <View style={styles.trustNote}><Text style={styles.lock}>⌾</Text><View><Text style={styles.trustTitle}>بياناتك محفوظة بأمان</Text><Text style={styles.trustBody}>نستخدم تشفيرًا لحماية ملفاتك ومستنداتك القانونية.</Text></View></View>
      </ScrollView>
    </ScreenContainer>
  );
}

function Stat({ value, label }: { value: string; label: string }) { return <View style={styles.stat}><Text style={styles.statValue}>{value}</Text><Text style={styles.statLabel}>{label}</Text></View>; }

const styles = StyleSheet.create({
  content: { padding: 20, paddingBottom: 36, gap: 18, direction: "rtl" },
  headerRow: { flexDirection: "row-reverse", justifyContent: "space-between", alignItems: "center" },
  brandLockup: { flexDirection: "row-reverse", alignItems: "center", gap: 10 },
  headerLogo: { width: 46, height: 46 },
  eyebrow: { color: "#9C9DA4", fontSize: 11, textAlign: "right" },
  brandName: { color: "#F5F0E6", fontSize: 17, fontWeight: "800", textAlign: "right" },
  bell: { width: 42, height: 42, borderRadius: 14, borderWidth: 1, borderColor: "#2D3038", alignItems: "center", justifyContent: "center", position: "relative" },
  bellText: { color: "#D9A441", fontSize: 23, transform: [{ rotate: "180deg" }] },
  notificationDot: { width: 7, height: 7, borderRadius: 4, backgroundColor: "#D9A441", position: "absolute", top: 8, right: 8, borderWidth: 1, borderColor: "#101216" },
  hero: { minHeight: 164, borderRadius: 24, backgroundColor: "#1B1D23", overflow: "hidden", padding: 20, flexDirection: "row", alignItems: "center", borderWidth: 1, borderColor: "#2B2D35" },
  heroCopy: { flex: 1, alignItems: "flex-end" },
  heroKicker: { color: "#D9A441", fontSize: 12, fontWeight: "700", marginBottom: 8 },
  heroTitle: { color: "#FCF8F0", fontSize: 25, fontWeight: "900", lineHeight: 32, textAlign: "right" },
  heroBody: { color: "#A8A9AF", fontSize: 12, lineHeight: 19, marginTop: 10, textAlign: "right" },
  heroLogo: { width: 105, height: 125, opacity: 0.9, marginLeft: -8 },
  sectionHeader: { flexDirection: "row-reverse", justifyContent: "space-between", alignItems: "center", marginTop: 3 },
  sectionTitle: { color: "#F4EFE6", fontSize: 17, fontWeight: "800" },
  sectionLink: { color: "#D9A441", fontSize: 12, fontWeight: "700" },
  statsRow: { flexDirection: "row-reverse", backgroundColor: "#191B20", borderRadius: 18, paddingVertical: 16, borderWidth: 1, borderColor: "#292B32" },
  stat: { flex: 1, alignItems: "center", borderLeftWidth: 1, borderLeftColor: "#303139" },
  statValue: { color: "#D9A441", fontSize: 24, fontWeight: "900" },
  statLabel: { color: "#95969D", fontSize: 11, marginTop: 3 },
  actionsRow: { flexDirection: "row-reverse", gap: 9 },
  actionCard: { flex: 1, minHeight: 92, backgroundColor: "#1A1C22", borderRadius: 17, borderWidth: 1, borderColor: "#2B2D34", padding: 12, justifyContent: "space-between", alignItems: "flex-end" },
  actionIcon: { color: "#D9A441", fontSize: 23, alignSelf: "flex-start" },
  actionLabel: { color: "#EAE6DD", fontSize: 12, fontWeight: "700", textAlign: "right" },
  hearingCard: { flexDirection: "row-reverse", alignItems: "center", backgroundColor: "#E7C477", borderRadius: 20, padding: 15, gap: 13 },
  dateBlock: { backgroundColor: "#17191E", borderRadius: 14, width: 58, height: 67, alignItems: "center", justifyContent: "center" },
  dateDay: { color: "#F8E6B8", fontSize: 25, fontWeight: "900" },
  dateMonth: { color: "#B7A878", fontSize: 10, fontWeight: "700" },
  hearingCopy: { flex: 1, alignItems: "flex-end" },
  hearingTitle: { color: "#1C1B18", fontSize: 14, fontWeight: "900", textAlign: "right" },
  hearingMeta: { color: "#655331", fontSize: 11, marginTop: 4, textAlign: "right" },
  statusPill: { flexDirection: "row-reverse", gap: 5, alignItems: "center", marginTop: 8, backgroundColor: "#F1DCA8", borderRadius: 10, paddingHorizontal: 8, paddingVertical: 4 },
  statusDot: { width: 6, height: 6, borderRadius: 3, backgroundColor: "#9A6B00" },
  statusText: { color: "#72500B", fontSize: 10, fontWeight: "800" },
  chevron: { color: "#8F7131", fontSize: 26, fontWeight: "300" },
  helperText: { color: "#777982", fontSize: 11, textAlign: "right", marginTop: -10 },
  caseRow: { flexDirection: "row-reverse", alignItems: "center", backgroundColor: "#191B20", borderRadius: 16, padding: 13, borderWidth: 1, borderColor: "#292B32", gap: 10 },
  caseRowActive: { borderColor: "#66501D" },
  caseAccent: { width: 4, height: 43, borderRadius: 3 },
  caseInfo: { flex: 1, alignItems: "flex-end" },
  caseTitle: { color: "#F0ECE4", fontSize: 14, fontWeight: "800" },
  caseNumber: { color: "#8E9097", fontSize: 11, marginTop: 5 },
  caseStatus: { alignItems: "flex-start", gap: 2 },
  caseStatusText: { fontSize: 10, fontWeight: "800" },
  trustNote: { flexDirection: "row-reverse", gap: 10, backgroundColor: "#17191E", padding: 14, borderRadius: 16, borderWidth: 1, borderColor: "#272930", alignItems: "center" },
  lock: { color: "#D9A441", fontSize: 22 },
  trustTitle: { color: "#D9D5CB", fontSize: 12, fontWeight: "800", textAlign: "right" },
  trustBody: { color: "#7F8188", fontSize: 10, marginTop: 3, textAlign: "right" },
  pressed: { opacity: 0.72 },
});
