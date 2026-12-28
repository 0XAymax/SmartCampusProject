import NextAuth from "next-auth";
import Credentials from "next-auth/providers/credentials";
import type { LoginResponse } from "@/lib/types/user.types";

if (!process.env.AUTH_SECRET) throw new Error("Missing env: AUTH_SECRET");
if (!process.env.API_BASE_URL) throw new Error("Missing env: API_BASE_URL");

export const { handlers, auth, signIn, signOut } = NextAuth({
  providers: [
    Credentials({
      credentials: {
        email: { label: "Email", type: "email" },
        password: { label: "Password", type: "password" },
      },
      async authorize(credentials) {
        if (!credentials?.email || !credentials?.password) return null;

        try {
          const res = await fetch(`${process.env.API_BASE_URL}/api/auth/login`, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({
              email: credentials.email,
              password: credentials.password,
            }),
          });

          if (!res.ok) return null;

          const data: LoginResponse = await res.json();

          // Return a user object — NextAuth merges this into the JWT
          return {
            id: credentials.email as string,
            email: credentials.email as string,
            accessToken: data.accessToken,
            tokenType: data.tokenType,
            expiresIn: data.expiresIn,
          };
        } catch (error) {
          console.error("[auth] Login request failed:", error);
          return null;
        }
      },
    }),
  ],
  trustHost: true,
  session: {
    strategy: "jwt",
  },
  callbacks: {
    async jwt({ token, user }) {
      // On initial sign-in `user` is populated from `authorize`
      if (user) {
        token.accessToken = (user as { accessToken: string }).accessToken;
        token.expiresIn = (user as { expiresIn: number }).expiresIn;
      }
      return token;
    },
    session({ session, token }) {
      session.accessToken = token.accessToken as string;
      return session;
    },
  },
  pages: {
    signIn: "/sign-in",
  },
});
