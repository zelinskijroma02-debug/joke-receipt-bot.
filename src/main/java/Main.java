import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.api.methods.send.SendDocument;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.InputFile;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Main extends TelegramLongPollingBot {

    private final String BOT_TOKEN = "9040111346:AAG3EI82H6y3G_E7yBl39sJyQUPaut268Dk";

    public static void main(String[] args) throws Exception {
        TelegramBotsApi botsApi = new TelegramBotsApi(DefaultBotSession.class);
        botsApi.registerBot(new Main());
        System.out.println("Бот успешно запущен!");
    }

    @Override
    public String getBotUsername() {
        return "MechtaJokeBot";
    }

    @Override
    public String getBotToken() {
        return BOT_TOKEN;
    }

    @Override
    public void onUpdateReceived(Update update) {
        if (update.hasMessage() && update.getMessage().hasText()) {
            String text = update.getMessage().getText();
            long chatId = update.getMessage().getChatId();

            if (text.equals("/start")) {
                sendText(chatId, "Привет! Отправь 5 параметров через запятую:\n" +
                        "ФИО, Номер, Сумма, Дата, Банк\n\n" +
                        "Пример:\nИванов Иван Иванович, +7 (999) 123-45-67, 1 000 000, 19.12.2026 19:30, Банк Мечта\n\n" +
                        "(Вместо даты можно написать слово «авто», чтобы подставилось текущее время)");
                return;
            }

            String[] parts = text.split(",");
            if (parts.length < 5) {
                sendText(chatId, "Ошибка! Нужно указать 6 значений через запятую:\nФИО, Номер, Сумма, Дата, Банк");
                return;
            }

            String name = parts[0].trim();
            String phone = parts[1].trim();
            String amount = parts[2].trim();
            String date = parts[3].trim();
            String bank = parts[4].trim();

            if (date.equalsIgnoreCase("авто")) {
                date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"));
            }

            try {
                File pdfFile = generatePdf(name, phone, amount, date, bank);
                SendDocument doc = new SendDocument();
                doc.setChatId(chatId);
                doc.setDocument(new InputFile(pdfFile, "chek.pdf"));
                execute(doc);
                pdfFile.delete();
            } catch (Exception e) {
                e.printStackTrace();
                sendText(chatId, "Ошибка при создании PDF: " + e.getMessage());
            }
        }
    }

    private File generatePdf(String name, String phone, String amount, String date, String bank) throws Exception {
        InputStream is = getClass().getClassLoader().getResourceAsStream("template.html");
        String html = new String(is.readAllBytes(), StandardCharsets.UTF_8);

        html = html.replace("{{NAME}}", name)
                   .replace("{{PHONE}}", phone)
                   .replace("{{AMOUNT}}", amount)
                   .replace("{{DATE}}", date)
                   .replace("{{BANK}}", bank);

        String baseUrl = getClass().getClassLoader().getResource("template.html").toString();

        File outputFile = File.createTempFile("receipt_", ".pdf");
        try (OutputStream os = new FileOutputStream(outputFile)) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFastMode();
            builder.withHtmlContent(html, baseUrl);
            builder.toStream(os);
            builder.run();
        }
        return outputFile;
    }

    private void sendText(long chatId, String text) {
        SendMessage msg = new SendMessage();
        msg.setChatId(chatId);
        msg.setText(text);
        try {
            execute(msg);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
