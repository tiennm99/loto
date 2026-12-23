<script>
  import { resolve } from "$app/paths";
</script>

<footer
  class="mt-8 text-center text-sm text-slate-500 dark:text-slate-400 space-y-2"
>
  <p class="px-4">
    Lấy cảm hứng từ những buổi họp lớp thiếu bộ lô tô của TN1 (2014–2017)
  </p>
  <p class="flex items-center justify-center gap-1">
    Made by
    <a
      href="https://miti99.com"
      target="_blank"
      rel="noopener noreferrer"
      class="text-rose-600 dark:text-rose-400 hover:underline"
    >
      miti99
    </a>
    with ❤️
  </p>
  <p>
    <a
      href={resolve("/privacy")}
      class="inline-flex min-h-11 items-center px-3 hover:underline"
    >
      Quyền riêng tư
    </a>
  </p>
</footer>
