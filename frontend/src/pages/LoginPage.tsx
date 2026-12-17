import { useEffect, useState } from 'react';
import { isAxiosError } from 'axios';
import {Link} from 'react-router-dom';
import { z } from 'zod';
import { zodResolver} from '@hookform/resolvers/zod';
import { useForm } from 'react-hook-form';
import { login } from '../services/authService';
import { useNavigate } from 'react-router-dom';
import { saveTokens } from '../utils/tokenStorage';

const loginSchema = z.object({
    username: z
        .string()
        .min(3, "Username must have at least 3 characters"),

    password: z
        .string()
        .min(4, "Password must have at least 4 characters"),
});

type LoginFormData = z.infer<typeof loginSchema>;

// The free demo backend sleeps when idle; after this long we tell the user why it is slow
const SLOW_RESPONSE_MS = 5000;

export default function LoginPage() {
    
    const {
        register,
        handleSubmit,
        formState: { errors, isSubmitting },
    } = useForm<LoginFormData>({
        resolver: zodResolver(loginSchema)
    });
    
    const navigate = useNavigate();

    const [loginError, setLoginError] = useState<string | null>(null);
    const [isSlow, setIsSlow] = useState(false);

    // While a login is in flight, show a hint if the server takes long to answer
    useEffect(() => {
        if (!isSubmitting) {
            setIsSlow(false);
            return;
        }
        const timer = setTimeout(() => setIsSlow(true), SLOW_RESPONSE_MS);
        return () => clearTimeout(timer);
    }, [isSubmitting]);

    const onSubmit = async (data: LoginFormData) => {
        setLoginError(null);

        try {
            const response = await login(data);

            saveTokens(
                response.accessToken, 
                response.refreshToken
            );

            navigate('/dashboard');

        } catch (error) {
            if (isAxiosError(error) && error.response?.status === 401) {
                setLoginError("Invalid username or password.");
            } else {
                setLoginError("Could not reach the server. Please try again in a moment.");
            }
        }
    };

    return (
        <div>
            <h1>Login</h1>

            <form onSubmit={handleSubmit(onSubmit)}>
                <div>
                <input
                    type="text"
                    placeholder="Username"
                    {...register("username")}
                />
                {errors.username && (
                    <p>{errors.username.message}</p>
                )}
                </div>

                <div>
                <input
                    type="password"
                    placeholder="Password"
                    {...register("password")}
                />
                {errors.password && (
                    <p>{errors.password.message}</p>
                )}
                </div>

                {/* Disabled while the request runs, so a double click sends only one login */}
                <button type="submit" disabled={isSubmitting}>
                    {isSubmitting ? "Signing in..." : "Login"}
                </button>

                {isSlow && (
                    <p>The demo server is waking up after being idle. This can take up to a minute.</p>
                )}

                {loginError && (
                    <p role="alert">{loginError}</p>
                )}

            </form>

            <Link to="/register">
                Create an account
            </Link>
        </div>
    );
}
