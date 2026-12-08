package com.evmap;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class EvMapApplication {

    public static void main(String[] args) {
        SpringApplication.run(EvMapApplication.class, args);
    }
}

/*
 * EvMapApplication.java par Right-click -> Run As -> Java Application karein.
Console me Tomcat started on port 8091 aane par browser me open karein: http://localhost:8091


1. DEMO LOGIN ACCOUNTS (DEVELOPMENT ONLY)
-----------------------------------------
Admin:
  Email     : admin@evmap.demo
  Password  : DemoAdmin@123
  Dashboard : /admin/dashboard

Station Owner:
  Email     : owner@evmap.demo
  Password  : DemoOwner@123
  Dashboard : /owner/dashboard

EV Driver (Normal User):
  Email     : user@evmap.demo
  Password  : DemoUser@123
  Pages     : /map, /my-bookings, /profile
*/
