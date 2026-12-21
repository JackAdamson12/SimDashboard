package simdashboard.simdash;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.context.ConfigurableApplicationContext;

@SpringBootApplication
@EnableScheduling
public class SimdashApplication {

	public static void main(String[] args) {
        ConfigurableApplicationContext context = SpringApplication.run(SimdashApplication.class, args);
        int port = context.getEnvironment().getProperty("local.server.port", Integer.class, 8080);
        System.out.println("SimDash Dashbord adress: http://localhost:" + port + "/dashboard.html?v=mobile6");
        DashboardQrCode.print(context.getEnvironment().getProperty("simdash.host"), port);
        System.out.println("Start game and ride on track.");
	}

}
