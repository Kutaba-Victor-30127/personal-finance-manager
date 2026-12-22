import { useState } from "react";
import { Link as RouterLink, useNavigate } from "react-router-dom";
import { useForm, type Path } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { Alert, Button, Link, Stack, TextField, Typography } from "@mui/material";

import AuthCard from "../components/AuthCard";
import { login, register as registerUser } from "../services/authService";
import { saveTokens } from "../utils/tokenStorage";
import { apiErrorMessage } from "../utils/apiError";
import { useSlowRequestHint } from "../utils/useSlowRequestHint";

// Same limits as RegisterRequest on the backend, so most mistakes are caught before a request
const registerSchema = z
    .object({
        username: z
            .string()
            .trim()
            .min(3, "Username must be between 3 and 30 characters")
            .max(30, "Username must be between 3 and 30 characters"),
        password: z
            .string()
            .min(8, "Password must be between 8 and 72 characters")
            .max(72, "Password must be between 8 and 72 characters"),
        confirmPassword: z.string(),
    })
    .refine((data) => data.password === data.confirmPassword, {
        message: "Passwords do not match",
        path: ["confirmPassword"],
    });

type RegisterFormData = z.infer<typeof registerSchema>;

export default function RegisterPage() {

    const {
        register,
        handleSubmit,
        formState: { errors, isSubmitting },
    } = useForm<RegisterFormData>({
        resolver: zodResolver(registerSchema),
    });

    const navigate = useNavigate();
    const [registerError, setRegisterError] = useState<string | null>(null);
    const isSlow = useSlowRequestHint(isSubmitting);

    // MUI TextField needs react-hook-form's ref on the <input>, not on the wrapper
    const field = (name: Path<RegisterFormData>) => {
        const { ref, ...rest } = register(name);
        return { ...rest, inputRef: ref };
    };

    const onSubmit = async ({ username, password }: RegisterFormData) => {
        setRegisterError(null);

        try {
            await registerUser({ username, password });
        } catch (error) {
            // e.g. 409 "Username is already taken" or a 400 validation message from the backend
            setRegisterError(apiErrorMessage(error, "Registration failed. Please try again."));
            return;
        }

        try {
            // Log the new user in right away instead of sending them back to the login form
            const response = await login({ username, password });
            saveTokens(response.accessToken, response.refreshToken);
            navigate("/dashboard");
        } catch {
            navigate("/login");
        }
    };

    return (
        <AuthCard title="Create an account" subtitle="Start tracking your income and expenses.">
            <form noValidate onSubmit={handleSubmit(onSubmit)}>
            <Stack spacing={2}>

                <TextField
                    label="Username"
                    autoComplete="username"
                    autoFocus
                    fullWidth
                    {...field("username")}
                    error={Boolean(errors.username)}
                    helperText={errors.username?.message ?? "3 to 30 characters"}
                />

                <TextField
                    label="Password"
                    type="password"
                    autoComplete="new-password"
                    fullWidth
                    {...field("password")}
                    error={Boolean(errors.password)}
                    helperText={errors.password?.message ?? "At least 8 characters"}
                />

                <TextField
                    label="Confirm password"
                    type="password"
                    autoComplete="new-password"
                    fullWidth
                    {...field("confirmPassword")}
                    error={Boolean(errors.confirmPassword)}
                    helperText={errors.confirmPassword?.message}
                />

                {registerError && <Alert severity="error">{registerError}</Alert>}

                {isSlow && (
                    <Alert severity="info">
                        The demo server is waking up after being idle. This can take up to a minute.
                    </Alert>
                )}

                <Button type="submit" variant="contained" size="large" disabled={isSubmitting}>
                    {isSubmitting ? "Creating account..." : "Create account"}
                </Button>

                <Typography variant="body2" color="text.secondary" sx={{ textAlign: "center" }}>
                    Already have an account?{" "}
                    <Link component={RouterLink} to="/login">
                        Log in
                    </Link>
                </Typography>
            </Stack>
            </form>
        </AuthCard>
    );
}
