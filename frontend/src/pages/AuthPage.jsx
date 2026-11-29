import { useEffect, useRef, useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router';
import { signup } from '../api/auth-api.js';
import { useAuth } from '../hooks/use-auth.js';
import Button from '../components/Button.jsx';
import InputField from '../components/InputField.jsx';

export default function AuthPage({ isSignup = false }) {
  const { login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const lock = useRef(false);
  const request = useRef(null);
  const active = useRef(true);
  const [isPending, setIsPending] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    active.current = true;
    return () => {
      active.current = false;
      request.current?.abort();
    };
  }, []);

  async function handleSubmit(event) {
    event.preventDefault();
    if (lock.current) return;
    lock.current = true;
    const controller = new AbortController();
    request.current = controller;
    setIsPending(true);
    setError('');
    const data = Object.fromEntries(new FormData(event.currentTarget));

    try {
      if (isSignup) {
        await signup(data, { signal: controller.signal });
        if (controller.signal.aborted) return;
        navigate('/login', {
          replace: true,
          state: { message: '회원가입이 완료되었습니다. 로그인해 주세요.' },
        });
      } else {
        const hasLoggedIn = await login(data, {
          signal: controller.signal,
          onAuthenticated: () => {
            if (request.current === controller) request.current = null;
          },
        });
        if (!hasLoggedIn || controller.signal.aborted) return;
        const from = location.state?.from;
        navigate(
          typeof from === 'string' &&
            from.startsWith('/') &&
            !from.startsWith('//')
            ? from
            : '/my',
          { replace: true },
        );
      }
    } catch (failure) {
      if (active.current && !controller.signal.aborted) {
        setError(failure.message);
      }
    } finally {
      lock.current = false;
      if (active.current && !controller.signal.aborted) setIsPending(false);
      if (request.current === controller) request.current = null;
    }
  }

  return (
    <section className="mx-auto max-w-xl py-5 sm:py-10">
      <div className="rounded-card border border-border bg-background p-5 sm:p-10">
        <p className="text-xs font-bold tracking-[0.18em] text-secondary">
          KIX MEMBER
        </p>
        <h1 className="mb-3 mt-2 text-3xl font-black">
          {isSignup ? '회원가입' : '로그인'}
        </h1>
        <p className="mb-7 text-sm leading-relaxed text-secondary">
          {isSignup
            ? 'KIX 계정을 만들고 스니커즈를 둘러보세요.'
            : 'KIX에 오신 것을 환영합니다.'}
        </p>
        {location.state?.message && (
          <p
            role="status"
            className="mb-6 rounded-button bg-accent/35 px-4 py-3 text-sm font-bold"
          >
            {location.state.message}
          </p>
        )}
        <form
          onSubmit={handleSubmit}
          className="space-y-5"
          aria-busy={isPending}
        >
          <InputField
            label="이메일"
            name="email"
            type="email"
            autoComplete="email"
            required
            maxLength={255}
          />
          {isSignup && (
            <InputField
              label="닉네임"
              name="nickname"
              autoComplete="nickname"
              required
              maxLength={30}
            />
          )}
          <InputField
            label="비밀번호"
            name="password"
            type="password"
            autoComplete={isSignup ? 'new-password' : 'current-password'}
            required
            minLength={isSignup ? 8 : undefined}
            maxLength={isSignup ? 50 : undefined}
          />
          {error && (
            <p
              role="alert"
              className="rounded-button bg-red-50 px-4 py-3 text-sm text-danger-text"
            >
              {error}
            </p>
          )}
          <Button type="submit" className="w-full" disabled={isPending}>
            {isPending ? '요청 중…' : isSignup ? '가입하기' : '로그인'}
          </Button>
        </form>
        <p className="mt-6 text-sm text-secondary">
          {isSignup ? '이미 계정이 있나요?' : '아직 계정이 없나요?'}{' '}
          <Link
            className="font-bold text-primary underline underline-offset-4"
            to={isSignup ? '/login' : '/signup'}
          >
            {isSignup ? '로그인' : '회원가입'}
          </Link>
        </p>
        <p className="mt-5 border-t border-border pt-4 text-xs text-secondary">
          새로고침하면 로그인 상태가 초기화됩니다. 실제 인증은 백엔드에서
          확인합니다.
        </p>
      </div>
    </section>
  );
}
