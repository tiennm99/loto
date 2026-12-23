<script>
  import { resolve } from "$app/paths";

  const ISSUES_URL = "https://github.com/tiennm99/loto/issues";
</script>

<svelte:head>
  <title>Chính sách quyền riêng tư - Lô tô</title>
  <meta
    name="description"
    content="Chính sách quyền riêng tư của ứng dụng Lô tô: không thu thập, không gửi đi và không chia sẻ dữ liệu cá nhân."
  />
</svelte:head>

{#snippet section(/** @type {string} */ title, /** @type {string} */ body)}
  <h3>{title}</h3>
  <p>{body}</p>
{/snippet}

{#snippet issuesLink()}
  <!-- The address itself is the text, so it also survives printing. -->
  <a href={ISSUES_URL} rel="noopener noreferrer" class="link break-words"
    >{ISSUES_URL}</a
  >
{/snippet}

<main
  class="policy mx-auto w-full max-w-2xl px-4 pt-6 pb-12 text-base text-slate-700 dark:text-slate-200"
>
  <a href={resolve("/(game)")} class="link inline-flex min-h-11 items-center">
    ← Về trang Lô tô
  </a>

  <h1>Chính sách quyền riêng tư</h1>
  <p>
    Ứng dụng Android: Lô tô (com.miti99.loto)<br />
    Nhà phát triển: miti99<br />
    Ngày có hiệu lực: 23/12/2026
  </p>

  {@render section(
    "1. Tóm tắt",
    "Ứng dụng không thu thập, không gửi đi và không chia sẻ dữ liệu cá nhân của bạn. Nhà phát triển không nhận được dữ liệu nào từ ứng dụng.",
  )}
  {@render section(
    "2. Dữ liệu lưu trên thiết bị",
    "Ứng dụng lưu các lựa chọn cài đặt (chế độ, giao diện, âm thanh, giọng đọc, tốc độ, màu sắc, cỡ chữ) và ván đang chơi (bảng, các ô đã đánh dấu, các số đã xổ và chưa xổ, thời điểm bắt đầu ván) trong bộ nhớ riêng của ứng dụng. Dữ liệu này chỉ dùng để ứng dụng hoạt động.",
  )}
  {@render section(
    "3. Sao lưu của Android",
    "Nếu bạn bật tính năng sao lưu của Android, hệ điều hành có thể sao lưu phần cài đặt của ứng dụng vào tài khoản sao lưu của bạn. Khi bạn chuyển dữ liệu sang thiết bị mới, phần cài đặt cũng có thể được chuyển theo. Ván đang chơi không được sao lưu hay chuyển đi. Nhà phát triển không truy cập được bản sao lưu này. Bạn có thể tắt sao lưu trong phần cài đặt của thiết bị.",
  )}
  {@render section(
    "4. Quyền truy cập",
    "Ứng dụng chỉ dùng quyền rung để phản hồi khi chạm. Ứng dụng không có quyền truy cập Internet và không dùng vị trí, micro, máy ảnh, danh bạ hay tệp của bạn.",
  )}
  {@render section(
    "5. Quảng cáo, phân tích và bên thứ ba",
    "Ứng dụng không có quảng cáo, không có công cụ phân tích hay theo dõi, không có tài khoản và không bán hàng trong ứng dụng. Google Play có thể xử lý dữ liệu khi bạn tải ứng dụng, theo chính sách của Google.",
  )}
  {@render section(
    "6. Liên kết ngoài",
    "Khi bạn chạm vào tên tác giả ở cuối màn hình hoặc liên kết ở mục Liên hệ, trình duyệt sẽ mở trang miti99.com hoặc github.com. Các trang đó nằm ngoài ứng dụng và không thuộc phạm vi chính sách này.",
  )}
  {@render section(
    "7. Lưu giữ và xoá dữ liệu",
    "Dữ liệu ở lại trên thiết bị cho đến khi bạn xoá dữ liệu ứng dụng hoặc gỡ ứng dụng. Bản sao lưu của Android được quản lý trong tài khoản của bạn.",
  )}
  {@render section(
    "8. Trẻ em",
    "Ứng dụng không thu thập dữ liệu của bất kỳ ai, kể cả trẻ em.",
  )}
  {@render section(
    "9. Thay đổi",
    "Nếu chính sách thay đổi, bản mới và ngày có hiệu lực mới sẽ được đăng tại trang này và có trong bản cập nhật của ứng dụng.",
  )}
  <h3>10. Liên hệ</h3>
  <p>{@render issuesLink()}</p>
  {@render section(
    "11. Phiên bản web",
    "Bản web cũng không có quảng cáo, công cụ phân tích hay tài khoản. Cài đặt và ván đang chơi nằm trong bộ nhớ của trình duyệt trên thiết bị của bạn cho đến khi bạn xoá dữ liệu trang web. Nhà cung cấp dịch vụ lưu trữ trang web có thể giữ nhật ký truy cập thông thường, chẳng hạn địa chỉ IP và thời điểm truy cập.",
  )}

  <section
    lang="en"
    class="mt-12 border-t border-slate-300 pt-8 dark:border-slate-700"
  >
    <h2>Privacy policy</h2>
    <p>
      Android app: Lô tô (com.miti99.loto)<br />
      Developer: miti99<br />
      Effective date: 23 December 2026
    </p>

    {@render section(
      "1. Summary",
      "The app does not collect, transmit or share your personal data. The developer receives no data from the app.",
    )}
    {@render section(
      "2. Data kept on your device",
      "The app stores your settings (mode, theme, sound, voice, speed, colours, text size) and the round in progress (card, marked cells, drawn and remaining numbers, the time the round started) in its private storage. This data is used only to run the app.",
    )}
    {@render section(
      "3. Android backup",
      "If you turn on Android backup, the operating system may back up the app's settings to your backup account. When you transfer your data to a new device, the settings may move along with it. The round in progress is neither backed up nor transferred. The developer cannot access that backup. You can turn backup off in your device settings.",
    )}
    {@render section(
      "4. Permissions",
      "The app uses only the vibration permission, for touch feedback. It has no Internet permission and does not use your location, microphone, camera, contacts or files.",
    )}
    {@render section(
      "5. Ads, analytics and third parties",
      "The app has no ads, no analytics or tracking tools, no accounts and no in-app purchases. Google Play may process data when you download the app, under Google's own policy.",
    )}
    {@render section(
      "6. External links",
      "Tapping the author's name at the bottom of the screen or the link under Contact opens miti99.com or github.com in your browser. Those sites are outside the app and are not covered by this policy.",
    )}
    {@render section(
      "7. Retention and deletion",
      "Data stays on the device until you clear the app's data or uninstall it. Android backups are managed in your own account.",
    )}
    {@render section(
      "8. Children",
      "The app does not collect data from anyone, including children.",
    )}
    {@render section(
      "9. Changes",
      "If this policy changes, the new version and its effective date will be posted on this page and included in an update of the app.",
    )}
    <h3>10. Contact</h3>
    <p>{@render issuesLink()}</p>
    {@render section(
      "11. Web version",
      "The web version has no ads, analytics tools or accounts either. Your settings and the round in progress are kept in the browser's storage on your device until you clear the site's data. The hosting provider may keep standard access logs, such as the IP address and time of a visit.",
    )}
  </section>
</main>

<style>
  .policy h1,
  .policy h2 {
    margin: 0.5rem 0 0.75rem;
    font-size: 1.5rem;
    line-height: 1.25;
    font-weight: 700;
  }
  .policy h3 {
    margin: 1.5rem 0 0.25rem;
    font-size: 1.125rem;
    font-weight: 700;
  }
  .policy .link {
    color: #be123c;
    text-decoration: underline;
    text-underline-offset: 3px;
  }
  :global(.dark) .policy .link {
    color: #fb7185;
  }
</style>
