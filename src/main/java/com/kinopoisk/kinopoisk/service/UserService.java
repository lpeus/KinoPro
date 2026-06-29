package com.kinopoisk.kinopoisk.service;

import com.kinopoisk.kinopoisk.model.User;
import com.kinopoisk.kinopoisk.model.UserFilm;
import com.kinopoisk.kinopoisk.repository.UserFilmRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class UserService {
    private static final Logger logger = LoggerFactory.getLogger(UserService.class);
    private final JdbcTemplate jdbcTemplate;
    private final UserFilmRepository userFilmRepository;

    public UserService(JdbcTemplate jdbcTemplate, UserFilmRepository userFilmRepository) {
        this.jdbcTemplate = jdbcTemplate;
        this.userFilmRepository = userFilmRepository;
    }

    public User authenticate(String login, String password) {
        if (login == null || password == null || login.trim().isEmpty() || password.trim().isEmpty()) {
            logger.warn("Попытка входа с пустым логином или паролем");
            return null;
        }

        // Используем улучшенный запрос для получения пользователя с корректной проверкой подписки
        String sql = "SELECT *, " +
                "CASE WHEN HasSubscription = 1 AND (SubscriptionEnd IS NULL OR SubscriptionEnd > GETDATE()) " +
                "THEN 1 ELSE 0 END as HasSubscription " +
                "FROM [User] WHERE Login = ? AND Password = ?";
        try {
            logger.debug("Попытка аутентификации пользователя: {}", login);
            List<User> users = jdbcTemplate.query(sql,
                    new BeanPropertyRowMapper<>(User.class), login.trim(), password);

            if (users.isEmpty()) {
                logger.warn("Пользователь не найден или неверный пароль: {}", login);
                return null;
            }

            User user = users.get(0);
            // Убеждаемся, что Role установлен
            if (user.getRole() == null || user.getRole().trim().isEmpty()) {
                user.setRole("USER");
                logger.debug("Роль пользователя {} установлена как USER", login);
            }

            // Убеждаемся, что hasSubscription установлен корректно
            if (user.getHasSubscription() == null) {
                user.setHasSubscription(false);
            }

            logger.info("Успешная аутентификация пользователя: {} (роль: {}, подписка: {})",
                    login, user.getRole(), user.getHasSubscription());
            return user;
        } catch (EmptyResultDataAccessException e) {
            logger.warn("Пользователь не найден: {}", login);
            return null;
        } catch (Exception e) {
            logger.error("Ошибка при аутентификации пользователя {}: {}", login, e.getMessage(), e);

            // Пробуем старый запрос как запасной вариант
            try {
                String fallbackSql = "SELECT * FROM [User] WHERE Login = ? AND Password = ?";
                List<User> users = jdbcTemplate.query(fallbackSql,
                        new BeanPropertyRowMapper<>(User.class), login.trim(), password);

                if (users.isEmpty()) {
                    return null;
                }

                User user = users.get(0);
                if (user.getRole() == null || user.getRole().trim().isEmpty()) {
                    user.setRole("USER");
                }
                // Для старых запросов устанавливаем hasSubscription в false по умолчанию
                user.setHasSubscription(false);
                return user;
            } catch (Exception e2) {
                return null;
            }
        }
    }

    public boolean register(User user) {
        // Проверяем, существует ли пользователь с таким логином или email
        String checkSql = "SELECT COUNT(*) FROM [User] WHERE Login = ? OR (Email IS NOT NULL AND Email = ?)";
        Integer count = jdbcTemplate.queryForObject(checkSql, Integer.class, user.getLogin(),
                user.getEmail() != null ? user.getEmail() : "");

        if (count != null && count > 0) {
            return false;
        }

        // Регистрируем нового пользователя (используем только базовые колонки)
        // Пытаемся использовать расширенные колонки, если они есть
        String sql = "INSERT INTO [User] (Login, Password, Email, Role, HasSubscription) VALUES (?, ?, ?, 'USER', 0)";
        try {
            jdbcTemplate.update(sql, user.getLogin(), user.getPassword(),
                    user.getEmail() != null ? user.getEmail() : null);
            return true;
        } catch (Exception e) {
            // Если ошибка из-за отсутствия колонок, пробуем с базовыми
            logger.warn("Ошибка при регистрации с расширенными полями, пробуем базовые: {}", e.getMessage());
            try {
                sql = "INSERT INTO [User] (Login, Password) VALUES (?, ?)";
                jdbcTemplate.update(sql, user.getLogin(), user.getPassword());
                return true;
            } catch (Exception e2) {
                e2.printStackTrace();
                return false;
            }
        }
    }

    // ДОБАВЛЕНО: улучшенная покупка подписки
    public boolean purchaseSubscription(Integer userId) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime endDate = now.plusMonths(1); // Подписка на 1 месяц

        String sql = "UPDATE [User] SET HasSubscription = 1, SubscriptionStart = ?, SubscriptionEnd = ? WHERE Id = ?";
        try {
            jdbcTemplate.update(sql, now, endDate, userId);

            // Также обновляем поле hasSubscription для корректного отображения
            sql = "UPDATE [User] SET HasSubscription = 1 WHERE Id = ?";
            jdbcTemplate.update(sql, userId);

            logger.info("Пользователь {} оформил подписку до {}", userId, endDate);
            return true;
        } catch (Exception e) {
            e.printStackTrace();

            // Пробуем альтернативный запрос без SubscriptionStart
            try {
                sql = "UPDATE [User] SET HasSubscription = 1, SubscriptionEnd = ? WHERE Id = ?";
                jdbcTemplate.update(sql, endDate, userId);
                logger.info("Пользователь {} оформил подписку до {} (без SubscriptionStart)", userId, endDate);
                return true;
            } catch (Exception e2) {
                logger.error("Ошибка при оформлении подписки для пользователя {}: {}", userId, e2.getMessage());
                return false;
            }
        }
    }

    // ДОБАВЛЕНО: отмена подписки
    public boolean cancelSubscription(Integer userId) {
        String sql = "UPDATE [User] SET HasSubscription = 0, SubscriptionEnd = NULL WHERE Id = ?";
        try {
            jdbcTemplate.update(sql, userId);
            logger.info("Пользователь {} отменил подписку", userId);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    // ДОБАВЛЕНО: метод для получения пользователя с обновленными данными подписки
    public User getUserWithSubscriptionDetails(Integer userId) {
        String sql = "SELECT *, " +
                "CASE WHEN HasSubscription = 1 AND (SubscriptionEnd IS NULL OR SubscriptionEnd > GETDATE()) " +
                "THEN 1 ELSE 0 END as HasSubscription " +
                "FROM [User] WHERE Id = ?";
        try {
            User user = jdbcTemplate.queryForObject(sql, new BeanPropertyRowMapper<>(User.class), userId);

            // Убеждаемся, что hasSubscription установлен корректно
            if (user.getHasSubscription() == null) {
                user.setHasSubscription(false);
            }

            logger.debug("Получен пользователь {} с подпиской: {}", userId, user.getHasSubscription());
            return user;
        } catch (Exception e) {
            logger.error("Ошибка при получении пользователя с подпиской {}: {}", userId, e.getMessage());

            // Запасной вариант
            try {
                sql = "SELECT * FROM [User] WHERE Id = ?";
                User user = jdbcTemplate.queryForObject(sql, new BeanPropertyRowMapper<>(User.class), userId);
                if (user.getHasSubscription() == null) {
                    user.setHasSubscription(false);
                }
                return user;
            } catch (Exception e2) {
                return null;
            }
        }
    }

    // ДОБАВЛЕНО: Метод для получения оставшегося времени подписки
    public String getSubscriptionRemainingTime(Integer userId) {
        String sql = "SELECT SubscriptionEnd FROM [User] WHERE Id = ?";
        try {
            LocalDateTime endDate = jdbcTemplate.queryForObject(sql, LocalDateTime.class, userId);
            if (endDate == null) {
                return "Нет активной подписки";
            }

            LocalDateTime now = LocalDateTime.now();
            if (endDate.isBefore(now)) {
                return "Подписка истекла";
            }

            long days = java.time.Duration.between(now, endDate).toDays();
            if (days > 0) {
                return days + " дней";
            } else {
                long hours = java.time.Duration.between(now, endDate).toHours();
                return hours + " часов";
            }
        } catch (Exception e) {
            logger.error("Ошибка при получении оставшегося времени подписки для пользователя {}: {}", userId, e.getMessage());
            return "Неизвестно";
        }
    }

    // ДОБАВЛЕНО: проверка активной подписки
    public boolean hasActiveSubscription(Integer userId) {
        try {
            User user = getUserWithSubscriptionDetails(userId);
            return user != null && user.isSubscriptionActive();
        } catch (Exception e) {
            logger.error("Ошибка при проверке подписки для пользователя {}: {}", userId, e.getMessage());
            return false;
        }
    }

    // ДОБАВЛЕНО: обновление пользователя в сессии
    public User updateUserInSession(Integer userId) {
        return getUserWithSubscriptionDetails(userId);
    }

    public List<UserFilm> getUserFilms(Integer userId) {
        return userFilmRepository.findByUserId(userId);
    }

    // ДОБАВЛЕНО: получение фильмов по категории
    public List<UserFilm> getUserFilmsByCategory(Integer userId, Integer categoryId) {
        return userFilmRepository.findByUserIdAndCategoryId(userId, categoryId);
    }

    public void addFilmToWatchlist(Integer userId, Integer filmId) {
        userFilmRepository.addFilmToUserList(userId, filmId, 1);
    }

    public void markFilmAsWatched(Integer userId, Integer filmId) {
        userFilmRepository.addFilmToUserList(userId, filmId, 2);
    }

    public void addFilmToFavorites(Integer userId, Integer filmId) {
        userFilmRepository.addFilmToUserList(userId, filmId, 3);
    }

    public void removeFilmFromList(Integer userId, Integer filmId) {
        userFilmRepository.removeFilmFromUserList(userId, filmId);
    }

    public void addReview(Integer userFilmId, Integer rating, String description) {
        userFilmRepository.addReview(userFilmId, rating, description);
    }

    public boolean isFilmInUserList(Integer userId, Integer filmId) {
        String sql = "SELECT COUNT(*) FROM UserFilm WHERE UserId = ? AND FilmId = ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, userId, filmId);
        return count != null && count > 0;
    }

    // ДОБАВЛЕНО: Получить категорию фильма для пользователя
    public Integer getFilmCategoryId(Integer userId, Integer filmId) {
        String sql = "SELECT CategoryId FROM UserFilm WHERE UserId = ? AND FilmId = ?";
        try {
            Integer categoryId = jdbcTemplate.queryForObject(sql, Integer.class, userId, filmId);
            return categoryId;
        } catch (Exception e) {
            return null;
        }
    }

    // ДОБАВЛЕНО: обновление пользователя в базе
    public void updateUser(User user) {
        String sql = "UPDATE [User] SET Login = ?, Email = ?, HasSubscription = ?, SubscriptionEnd = ? WHERE Id = ?";
        jdbcTemplate.update(sql, user.getLogin(), user.getEmail(),
                user.getHasSubscription() != null && user.getHasSubscription() ? 1 : 0,
                user.getSubscriptionEnd(), user.getId());
    }

    // ДОБАВЛЕНО: Получение всех пользователей
    public List<User> getAllUsers() {
        String sql = "SELECT * FROM [User] ORDER BY Login";
        try {
            return jdbcTemplate.query(sql, new BeanPropertyRowMapper<>(User.class));
        } catch (Exception e) {
            e.printStackTrace();
            return List.of();
        }
    }

    // ДОБАВЛЕНО: Получение пользователей с активной подпиской
    public List<User> getUsersWithActiveSubscription() {
        String sql = "SELECT * FROM [User] WHERE HasSubscription = 1 AND (SubscriptionEnd IS NULL OR SubscriptionEnd > GETDATE())";
        try {
            return jdbcTemplate.query(sql, new BeanPropertyRowMapper<>(User.class));
        } catch (Exception e) {
            e.printStackTrace();
            return List.of();
        }
    }

    // ДОБАВЛЕНО: Блокировка пользователя
    public void blockUser(Integer userId) {
        // Проверяем наличие колонки IsBlocked перед использованием
        try {
            String sql = "UPDATE [User] SET IsBlocked = 1 WHERE Id = ?";
            jdbcTemplate.update(sql, userId);
        } catch (Exception e) {
            logger.warn("Колонка IsBlocked не найдена или ошибка при блокировке пользователя {}: {}", userId, e.getMessage());
            // Если колонки нет, просто логируем предупреждение
        }
    }

    // ДОБАВЛЕНО: Разблокировка пользователя
    public void unblockUser(Integer userId) {
        // Проверяем наличие колонки IsBlocked перед использованием
        try {
            String sql = "UPDATE [User] SET IsBlocked = 0 WHERE Id = ?";
            jdbcTemplate.update(sql, userId);
        } catch (Exception e) {
            logger.warn("Колонка IsBlocked не найдена или ошибка при разблокировке пользователя {}: {}", userId, e.getMessage());
            // Если колонки нет, просто логируем предупреждение
        }
    }

    // ДОБАВЛЕНО: Получение пользователя по ID
    public User getUserById(Integer userId) {
        String sql = "SELECT * FROM [User] WHERE Id = ?";
        try {
            User user = jdbcTemplate.queryForObject(sql, new BeanPropertyRowMapper<>(User.class), userId);
            if (user.getHasSubscription() == null) {
                user.setHasSubscription(false);
            }
            return user;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}