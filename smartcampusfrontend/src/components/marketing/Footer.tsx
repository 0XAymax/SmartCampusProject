import Logo from "../features/Logo";

export default function Footer() {
  return (
    <footer className="border-t border-border/50">
      <div className="mx-auto flex max-w-6xl items-center justify-between px-6 py-5">
        <Logo />
        <span className="text-sm text-muted-foreground">
          Built by Aymane Derrouich
        </span>
      </div>
    </footer>
  );
}
