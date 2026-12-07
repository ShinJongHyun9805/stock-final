export function StateMessage({
  message,
  tone = "muted",
}: {
  message: string;
  tone?: "muted" | "error";
}) {
  return (
    <div className={`px-4 py-10 text-center text-sm ${tone === "error" ? "text-red-300" : "text-gray-500"}`}>
      {message}
    </div>
  );
}
