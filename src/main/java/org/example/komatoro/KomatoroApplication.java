package org.example.komatoro;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class KomatoroApplication {

    public static void main(String[] args) {
        SpringApplication.run(KomatoroApplication.class, args);
    }

}

//TODO: Добавить логирование
//TODO: Добавить пагинацию для получения всех задач
//TODO: Добавить комбинированные dto, если будет нужен пользователь со статистикой и/или настройками
//TODO: Добавить смену пароля
//TODO: Добавить подтверждение почты
//TODO: Добавить тестирвоание


// Функциональные требования и нет
// API Gate way (Tyk, Kong)
// C4 диаграммы
// Rate limit, circule breaker
