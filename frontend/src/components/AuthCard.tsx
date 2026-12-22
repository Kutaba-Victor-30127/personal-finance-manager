import type { ReactNode } from "react";
import { Box, Card, CardContent, Stack, Typography } from "@mui/material";
import AccountBalanceWalletIcon from "@mui/icons-material/AccountBalanceWallet";

interface AuthCardProps {
  title: string;
  subtitle: string;
  children: ReactNode;
}

/**
 * Centered card shared by the login and register pages.
 * Full width on phones, at most 420 px wide on larger screens.
 */
export default function AuthCard({ title, subtitle, children }: AuthCardProps) {
  return (
    <Box
      component="main"
      sx={{
        minHeight: "100vh",
        display: "flex",
        alignItems: "center",
        justifyContent: "center",
        p: 2,
      }}
    >
      <Card sx={{ width: "100%", maxWidth: 420 }}>
        <CardContent sx={{ p: { xs: 3, sm: 4 } }}>
          <Stack spacing={1} sx={{ mb: 3, alignItems: "center", textAlign: "center" }}>
            <AccountBalanceWalletIcon color="primary" sx={{ fontSize: 44 }} />
            <Typography variant="overline" color="text.secondary">
              Personal Finance Manager
            </Typography>
            <Typography variant="h4" component="h1">
              {title}
            </Typography>
            <Typography color="text.secondary">{subtitle}</Typography>
          </Stack>

          {children}
        </CardContent>
      </Card>
    </Box>
  );
}
