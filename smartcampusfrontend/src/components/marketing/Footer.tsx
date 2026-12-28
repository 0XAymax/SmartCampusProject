import Logo from "../features/Logo";

export default function Footer() {
  return (
    <footer>
      <div className="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-4 px-6 py-8">
        <Logo />
        <span className="text-sm text-muted-foreground">
          Built by Aymane Derrouich
        </span>
      </div>
    </footer>
  );
}
