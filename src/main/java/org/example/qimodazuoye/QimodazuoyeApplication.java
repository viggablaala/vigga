package org.example.qimodazuoye;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("org.example.qimodazuoye.mapper")
public class QimodazuoyeApplication {

    public static void main(String[] args) {
        SpringApplication.run(QimodazuoyeApplication.class, args);
    }
}
