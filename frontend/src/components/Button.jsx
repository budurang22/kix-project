export default function Button({
  children,
  variant = 'primary',
  className = '',
  type = 'button',
  ...props
}) {
  const classes = [
    'inline-flex min-h-11 items-center justify-center rounded-button px-5 py-3 text-center font-bold transition-colors disabled:cursor-not-allowed disabled:opacity-45',
    variant === 'primary'
      ? 'bg-accent text-primary hover:bg-[#c7ed24]'
      : 'border border-primary bg-background hover:bg-surface',
    className,
  ]
    .filter(Boolean)
    .join(' ');

  return (
    <button type={type} className={classes} {...props}>
      {children}
    </button>
  );
}
