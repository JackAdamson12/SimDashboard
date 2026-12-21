package simdashboard.simdash;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.common.BitMatrix;

import java.awt.image.BufferedImage;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import javax.imageio.ImageIO;

public final class DashboardQrCode
{
    private DashboardQrCode() {}

    public static void print(String configuredHost, int port)
    {
        try
        {
            List<String> addresses = localAddresses();
            String host = configuredHost;

            if (host == null || host.isBlank())
            {
                if (addresses.isEmpty())
                {
                    System.out.println("Локальный IP не найден. QR-код для телефона недоступен.");
                    return;
                }
                host = addresses.get(0);
            }

            String url = "http://" + host + ":" + port + "/dashboard.html?v=mobile6";
            System.out.println("Дашборд для телефона: " + url);

            BitMatrix qr = new QRCodeWriter().encode(url, BarcodeFormat.QR_CODE, 1, 1);

            // Белые блоки и пробелы: QR-код для стандартной тёмной консоли Windows.
            for (int y = 0; y < qr.getHeight(); y++)
            {
                StringBuilder row = new StringBuilder();
                for (int x = 0; x < qr.getWidth(); x++)
                {
                    row.append(qr.get(x, y) ? "  " : "\u2588\u2588");
                }
                System.out.println(row);
            }

            // PNG на случай, если конкретный шрифт терминала искажает QR-код.
            int scale = 8;
            BufferedImage image = new BufferedImage(qr.getWidth() * scale,
                    qr.getHeight() * scale, BufferedImage.TYPE_BYTE_BINARY);
            for (int y = 0; y < image.getHeight(); y++)
            {
                for (int x = 0; x < image.getWidth(); x++)
                {
                    image.setRGB(x, y, qr.get(x / scale, y / scale)
                            ? 0xFF000000 : 0xFFFFFFFF);
                }
            }

            Path png = Files.createTempFile("simdash-qr-", ".png");
            ImageIO.write(image, "PNG", png.toFile());
            png.toFile().deleteOnExit();
            System.out.println("QR-код в PNG: " + png.toAbsolutePath());

            if (configuredHost == null || configuredHost.isBlank())
            {
                if (addresses.size() > 1)
                {
                    System.out.println("Если телефон не подключается, выбери IP из списка: " + addresses);
                    System.out.println("В application.yaml можно указать simdash.host.");
                }
            }
        }
        catch (Exception e)
        {
            System.out.println("Не удалось создать QR-код: " + e.getMessage());
        }
    }

    private static List<String> localAddresses() throws SocketException
    {
        List<String> addresses = new ArrayList<>();
        Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();

        if (interfaces == null)
        {
            return addresses;
        }

        while (interfaces.hasMoreElements())
        {
            NetworkInterface network = interfaces.nextElement();

            if (!network.isUp() || network.isLoopback() || network.isVirtual())
            {
                continue;
            }

            Enumeration<InetAddress> ips = network.getInetAddresses();
            while (ips.hasMoreElements())
            {
                InetAddress ip = ips.nextElement();
                if (ip instanceof Inet4Address && ip.isSiteLocalAddress())
                {
                    addresses.add(ip.getHostAddress());
                }
            }
        }

        return addresses;
    }
}
