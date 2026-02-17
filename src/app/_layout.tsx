import { GluestackUIProvider } from "@/components/ui/gluestack-ui-provider"
import { Redirect, Stack } from "expo-router"
import { StatusBar } from "expo-status-bar"
import "../global.css"
import { QueryProvider } from "@/provider/query-provider"

function RootLayoutNav() {
  // const { isSignedIn, isLoaded } = useAuth()
  // if (!isLoaded) return null
  // if (!isSignedIn) {
  //   return <Redirect href="/(auth)/login" />
  // }
  return <Redirect href="/(tabs)" />
}

export default function RootLayout() {
  return (
    <GluestackUIProvider mode="light">
      {/* <ClerkProvider
        tokenCache={tokenCache}
        publishableKey={process.env.EXPO_PUBLIC_CLERK_PUBLISHABLE_KEY as string}
      > */}
        <QueryProvider>
          <Stack screenOptions={{ headerShown: false }}>
            {/* layout chính */}
            <Stack.Screen name="(auth)" options={{ headerShown: false }} />
            <Stack.Screen name="(tabs)" options={{ headerShown: false }} />
          </Stack>
        </QueryProvider>

        <RootLayoutNav />
        <StatusBar style="auto" />
      {/* </ClerkProvider> */}
    </GluestackUIProvider>
  )
}
