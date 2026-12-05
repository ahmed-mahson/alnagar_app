import { Tabs } from "expo-router";
import { useSafeAreaInsets } from "react-native-safe-area-context";

import { HapticTab } from "@/components/haptic-tab";
import { IconSymbol } from "@/components/ui/icon-symbol";
import { Platform } from "react-native";
import { useColors } from "@/hooks/use-colors";

export default function TabLayout() {
  const colors = useColors();
  const insets = useSafeAreaInsets();
  const bottomPadding = Platform.OS === "web" ? 12 : Math.max(insets.bottom, 8);
  const tabBarHeight = 56 + bottomPadding;

  return (
    <Tabs
      screenOptions={{
          tabBarActiveTintColor: "#D9A441",
        headerShown: false,
        tabBarButton: HapticTab,
        tabBarStyle: {
          paddingTop: 8,
          paddingBottom: bottomPadding,
          height: tabBarHeight,
          backgroundColor: "#15171C",
          borderTopColor: "#2B2D34",
          borderTopWidth: 0.5,
        },
      }}
    >
      <Tabs.Screen
        name="index"
        options={{
          title: "الرئيسية",
          tabBarIcon: ({ color }) => <IconSymbol size={28} name="house.fill" color={color} />,
        }}
      />
      <Tabs.Screen
        name="cases"
        options={{ title: "القضايا", tabBarIcon: ({ color }) => <IconSymbol size={25} name="paperplane.fill" color={color} /> }}
      />
      <Tabs.Screen
        name="calendar"
        options={{ title: "التقويم", tabBarIcon: ({ color }) => <IconSymbol size={25} name="chevron.right" color={color} /> }}
      />
      <Tabs.Screen
        name="documents"
        options={{ title: "المستندات", tabBarIcon: ({ color }) => <IconSymbol size={25} name="chevron.left.forwardslash.chevron.right" color={color} /> }}
      />
      <Tabs.Screen
        name="profile"
        options={{ title: "حسابي", tabBarIcon: ({ color }) => <IconSymbol size={25} name="house.fill" color={color} /> }}
      />
    </Tabs>
  );
}
