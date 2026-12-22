import { useState } from "react";
import { Link as RouterLink, useNavigate } from "react-router-dom";
import { useForm, type Path } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { Alert, Button, Divider, Link, Stack, TextField, Typography } from "@mui/material";

import AuthCard from "../components/AuthCard";
import { login } from "../services/authService";
import { saveTokens } from "../utils/tokenStorage";
import { apiErrorMessage } from "../utils/apiError";
import { useSlowRequestHint } from "../utils/useSlowRequestHint";

const loginSchema = z.object({
    username: z.string().trim().min(1, "Username is required"),
    password: z.string().min(1, "Password is required"),
});

type LoginFormData = z.infer<typeof loginSchema>;

// Optional public demo account, set in Netlify. The button is hidden when they are missing.
const DEMO_USERNAME = import.meta.env.VITE_DEMO_USERNAME as string | undefined;
const DEMO_PASSWORD = import.meta.env.VITE_DEMO_PASSWORD as string | undefined;

export default function LoginPage() {

    const {
        register,
        handleSubmit,
        formState: { errors, isSubmitting },
    } = useForm<LoginFormData>({
        resolver: zodResolver(loginSchema),
    });

    const navigate = useNavigate();
    const [loginError, setLoginError] = useState<string | null>(null);
    const isSlow = useSlowRequestHint(isSubmitting);

    // MUI TextField needs react-hook-form's ref on the <input>, not on the wrapper
    const field = (name: Path<LoginFormData>) => {
        const { ref, ...rest } = register(name);
        return { ...rest, inputRef: ref };
    };

    const onSubmit = async (data: LoginFormData) => {
        setLoginError(null);

        try {
            const response = await login(data);
            saveTokens(response.accessToken, response.refreshToken);
            navigate("/dashboard");
        } catch (error) {
            // Unknown user and wrong password both come back as 401 with the same message
            setLoginError(apiErrorMessage(error, "Login failed. Please try again."));
        }
    };

    return (
        <AuthCard title="Welcome back" subtitle="Log in to see your dashboard.">
            <form noValidate onSubmit={handleSubmit(onSubmit)}>
            <Stack spacing={2}>

                <TextField
                    label="Username"
                    autoComplete="username"
                    autoFocus
                    fullWidth
                    {...field("username")}
                    error={Boolean(errors.username)}
                    helperText={errors.username?.message}
                />

                <TextField
                    label="Password"
                    type="password"
                    autoComplete="current-password"
                    fullWidth
                    {...field("password")}
                    error={Boolean(errors.password)}
                    helperText={errors.password?.message}
                />

                {loginError && <Alert severity="error">{loginError}</Alert>}

                {isSlow && (
                    <Alert severity="info">
                        The demo server is waking up after being idle. This can take up to a minute.
                    </Alert>
                )}

                {/* Disabled while the request runs, so a double click sends only one login */}
                <Button type="submit" variant="contained" size="large" disabled={isSubmitting}>
                    {isSubmitting ? "Signing in..." : "Log in"}
                </Button>

                {DEMO_USERNAME && DEMO_PASSWORD && (
                    <>
                        <Divider>or</Divider>
                        <Button
                            variant="outlined"
                            size="large"
                            disabled={isSubmitting}
                            onClick={() => {
                                setLoginError(null);
                                void onSubmit({ username: DEMO_USERNAME, password: DEMO_PASSWORD });
                            }}
                        >
                            Try the demo account
                        </Button>
                    </>
                )}

                <Typography variant="body2" color="text.secondary" sx={{ textAlign: "center" }}>
                    No account yet?{" "}
                    <Link component={RouterLink} to="/register">
                        Create one
                    </Link>
                </Typography>
            </Stack>
            </form>
        </AuthCard>
    );
}
