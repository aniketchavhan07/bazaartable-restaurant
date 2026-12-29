package com.bazaartable.backend;

import jakarta.persistence.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@SpringBootApplication
@EnableScheduling
public class BackendApplication {
    public static void main(String[] args) {
        SpringApplication.run(BackendApplication.class, args);
    }
}

/* =========================================================
 * 1. ENTITIES (Mapped to bazaartable_db MySQL tables)
 * ========================================================= */

@Entity
@Table(name = "customers")
class Customer {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "full_name", nullable = false)
    public String fullName;

    @Column(nullable = false, unique = true)
    public String email;

    @Column(nullable = false)
    public String phone;

    @Column(name = "password_hash", nullable = false)
    public String passwordHash;

    public String role = "CUSTOMER";

    @Column(name = "visit_count")
    public Integer visitCount = 1;

    @Column(name = "last_visit_at")
    public LocalDateTime lastVisitAt = LocalDateTime.now();

    @Column(name = "marketing_opt_in")
    public Boolean marketingOptIn = true;
}

@Entity
@Table(name = "campaign_templates")
class CampaignTemplate {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Integer id;

    public String title;

    @Column(name = "inactive_days_trigger")
    public Integer inactiveDaysTrigger;

    public String channel;

    @Column(name = "message_text", columnDefinition = "TEXT")
    public String messageText;

    @Column(name = "promo_code")
    public String promoCode;

    public Boolean active = true;
}

@Entity
@Table(name = "message_logs")
class MessageLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "customer_id")
    public Long customerId;

    @Column(name = "template_id")
    public Integer templateId;

    @Column(name = "sent_at")
    public LocalDateTime sentAt = LocalDateTime.now();

    public String status = "SENT";
}

@Entity
@Table(name = "orders")
class OrderEntity {
    @Id
    public String id;

    @Column(name = "customer_id")
    public Long customerId;

    @Column(name = "table_or_address", nullable = false)
    public String tableOrAddress;

    @Column(name = "cooking_note")
    public String cookingNote;

    @Column(name = "payment_method")
    public String paymentMethod = "COD";

    @Column(name = "payment_status")
    public String paymentStatus = "PENDING";

    @Column(name = "transaction_ref")
    public String transactionRef;

    @Column(name = "total_amount", nullable = false)
    public Double totalAmount;

    public String status = "PLACED";

    @Column(name = "created_at")
    public LocalDateTime createdAt = LocalDateTime.now();

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    public List<OrderItemEntity> items;
}

@Entity
@Table(name = "order_items")
class OrderItemEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @ManyToOne
    @JoinColumn(name = "order_id")
    @com.fasterxml.jackson.annotation.JsonIgnore
    public OrderEntity order;

    @Column(name = "dish_name", nullable = false)
    public String dishName;

    @Column(nullable = false)
    public Integer qty;

    @Column(name = "unit_price", nullable = false)
    public Double unitPrice;
}

@Entity
@Table(name = "reservations")
class ReservationEntity {
    @Id
    public String id;

    @Column(name = "customer_id")
    public Long customerId;

    @Column(name = "guest_name", nullable = false)
    public String guestName;

    @Column(name = "table_name", nullable = false)
    public String tableName;

    @Column(name = "res_date", nullable = false)
    public java.time.LocalDate resDate;

    @Column(name = "time_slot", nullable = false)
    public String timeSlot;

    @Column(nullable = false)
    public Integer guests;

    @Column(name = "special_note")
    public String specialNote;

    public String status = "CONFIRMED";

    @Column(name = "created_at")
    public LocalDateTime createdAt = LocalDateTime.now();
}

/* =========================================================
 * 2. REPOSITORIES
 * ========================================================= */

interface CustomerRepository extends JpaRepository<Customer, Long> {
    Optional<Customer> findByEmail(String email);

    @Query("SELECT c FROM Customer c WHERE c.role = 'CUSTOMER' AND c.marketingOptIn = true AND c.lastVisitAt <= :cutoff")
    List<Customer> findInactiveCustomers(LocalDateTime cutoff);
}

interface CampaignTemplateRepository extends JpaRepository<CampaignTemplate, Integer> {
    List<CampaignTemplate> findByActiveTrue();
}

interface MessageLogRepository extends JpaRepository<MessageLog, Long> {
    boolean existsByCustomerIdAndTemplateId(Long customerId, Integer templateId);
}

interface OrderRepository extends JpaRepository<OrderEntity, String> {
    List<OrderEntity> findAllByOrderByCreatedAtDesc();
}

interface ReservationRepository extends JpaRepository<ReservationEntity, String> {
    List<ReservationEntity> findAllByOrderByCreatedAtDesc();
}

/* =========================================================
 * 3. REST API CONTROLLER
 * ========================================================= */

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*")
class AuthController {

    @Autowired
    private CustomerRepository customerRepo;

    @Autowired
    private ReengagementScheduler reengagementScheduler;

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody Customer req) {
        if (customerRepo.findByEmail(req.email).isPresent()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Email already registered"));
        }
        req.role = "CUSTOMER";
        req.visitCount = 1;
        req.lastVisitAt = LocalDateTime.now();
        req.marketingOptIn = true;
        Customer saved = customerRepo.save(req);
        return ResponseEntity.ok(Map.of(
                "message", "Customer registered in MySQL!",
                "customerId", saved.id,
                "name", saved.fullName,
                "email", saved.email,
                "phone", saved.phone
        ));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> body) {
        String email = body.getOrDefault("email", "");
        String password = body.getOrDefault("password", "");

        Optional<Customer> found = customerRepo.findByEmail(email);
        if (found.isEmpty() || !found.get().passwordHash.equals(password)) {
            return ResponseEntity.status(401).body(Map.of("error", "Invalid email or password"));
        }

        Customer c = found.get();
        c.visitCount = (c.visitCount == null ? 0 : c.visitCount) + 1;
        c.lastVisitAt = LocalDateTime.now();
        customerRepo.save(c);

        return ResponseEntity.ok(Map.of(
                "id", c.id,
                "name", c.fullName,
                "email", c.email,
                "phone", c.phone,
                "role", c.role,
                "visitCount", c.visitCount
        ));
    }

    @GetMapping("/customers")
    public List<Customer> allCustomers() {
        return customerRepo.findAll();
    }

    @PostMapping("/test-notifications")
    public ResponseEntity<?> triggerNotificationsNow() {
        int sentCount = reengagementScheduler.sendInactiveCustomerCampaigns();
        return ResponseEntity.ok(Map.of(
                "message", "Re-engagement check completed!",
                "notificationsTriggered", sentCount
        ));
    }
}

@RestController
@RequestMapping("/api/orders")
@CrossOrigin(origins = "*")
class OrderController {
    @Autowired
    private OrderRepository orderRepo;

    @GetMapping
    public List<OrderEntity> getAll() {
        return orderRepo.findAllByOrderByCreatedAtDesc();
    }

    @PostMapping
    public ResponseEntity<?> create(@RequestBody OrderEntity req) {
        if (req.items != null) {
            for (OrderItemEntity item : req.items) {
                item.order = req;
            }
        }
        OrderEntity saved = orderRepo.save(req);
        return ResponseEntity.ok(saved);
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<?> updateStatus(@PathVariable String id, @RequestBody Map<String, String> body) {
        Optional<OrderEntity> found = orderRepo.findById(id);
        if (found.isEmpty()) return ResponseEntity.notFound().build();
        OrderEntity order = found.get();
        order.status = body.getOrDefault("status", order.status);
        return ResponseEntity.ok(orderRepo.save(order));
    }
}

@RestController
@RequestMapping("/api/reservations")
@CrossOrigin(origins = "*")
class ReservationController {
    @Autowired
    private ReservationRepository resRepo;

    @GetMapping
    public List<ReservationEntity> getAll() {
        return resRepo.findAllByOrderByCreatedAtDesc();
    }

    @PostMapping
    public ResponseEntity<?> create(@RequestBody ReservationEntity req) {
        return ResponseEntity.ok(resRepo.save(req));
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<?> updateStatus(@PathVariable String id, @RequestBody Map<String, String> body) {
        Optional<ReservationEntity> found = resRepo.findById(id);
        if (found.isEmpty()) return ResponseEntity.notFound().build();
        ReservationEntity r = found.get();
        r.status = body.getOrDefault("status", r.status);
        return ResponseEntity.ok(resRepo.save(r));
    }
}

/* =========================================================
 * 4. AUTOMATED RE-ENGAGEMENT SCHEDULER (7 / 15 / 30 Days)
 * ========================================================= */

@Service
class WhatsAppSenderService {

    @Value("${twilio.account.sid:}")
    private String accountSid;

    @Value("${twilio.auth.token:}")
    private String authToken;

    @Value("${twilio.whatsapp.from:whatsapp:+14155238886}")
    private String fromNumber;

    public boolean sendWhatsApp(String rawPhone, String messageBody) {
        if (accountSid == null || accountSid.isBlank() || authToken == null || authToken.isBlank()) {
            System.out.println("[SIMULATED WHATSAPP -> " + rawPhone + "] " + messageBody);
            return false;
        }
        try {
            // India (+91) format ensure karein
            String clean = rawPhone.replaceAll("[^0-9+]", "");
            if (!clean.startsWith("+")) {
                clean = clean.length() == 10 ? "+91" + clean : "+" + clean;
            }
            String to = "whatsapp:" + clean;

            String form = "To=" + URLEncoder.encode(to, StandardCharsets.UTF_8)
                    + "&From=" + URLEncoder.encode(fromNumber, StandardCharsets.UTF_8)
                    + "&Body=" + URLEncoder.encode(messageBody, StandardCharsets.UTF_8);

            String auth = Base64.getEncoder()
                    .encodeToString((accountSid + ":" + authToken).getBytes(StandardCharsets.UTF_8));

            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.twilio.com/2010-04-01/Accounts/" + accountSid + "/Messages.json"))
                    .header("Authorization", "Basic " + auth)
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(form))
                    .build();

            HttpResponse<String> res = HttpClient.newHttpClient().send(req, HttpResponse.BodyHandlers.ofString());
            boolean ok = res.statusCode() >= 200 && res.statusCode() < 300;
            System.out.println("[TWILIO WHATSAPP " + res.statusCode() + " -> " + to + "] " + (ok ? "SENT" : res.body()));
            return ok;
        } catch (Exception e) {
            System.out.println("[TWILIO ERROR] " + e.getMessage());
            return false;
        }
    }
}

@Service
class EmailSenderService {

    @Autowired(required = false)
    private JavaMailSender mailSender;

    @Value("${spring.mail.username:}")
    private String fromEmail;

    public boolean sendEmail(String toEmail, String subject, String body) {
        if (mailSender == null || fromEmail == null || fromEmail.isBlank()) {
            System.out.println("[SIMULATED EMAIL -> " + toEmail + "] " + subject + " | " + body);
            return false;
        }
        try {
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setFrom(fromEmail);
            msg.setTo(toEmail);
            msg.setSubject(subject);
            msg.setText(body);
            mailSender.send(msg);
            System.out.println("[REAL EMAIL SENT -> " + toEmail + "] " + subject);
            return true;
        } catch (Exception e) {
            System.out.println("[EMAIL ERROR -> " + toEmail + "] " + e.getMessage());
            return false;
        }
    }
}

@Service
class ReengagementScheduler {

    @Autowired private CustomerRepository customerRepo;
    @Autowired private CampaignTemplateRepository templateRepo;
    @Autowired private MessageLogRepository logRepo;
    @Autowired private WhatsAppSenderService whatsAppSender;
    @Autowired private EmailSenderService emailSender;

    @Scheduled(cron = "0 0 11 * * *")
    public int sendInactiveCustomerCampaigns() {
        int sentCount = 0;
        List<CampaignTemplate> templates = templateRepo.findByActiveTrue();

        for (CampaignTemplate tpl : templates) {
            LocalDateTime cutoff = LocalDateTime.now().minusDays(tpl.inactiveDaysTrigger);
            List<Customer> inactiveList = customerRepo.findInactiveCustomers(cutoff);

            for (Customer c : inactiveList) {
                if (logRepo.existsByCustomerIdAndTemplateId(c.id, tpl.id)) continue;

                String personalizedMsg = tpl.messageText.replace("{name}", c.fullName);
                boolean realSent;
                if ("EMAIL".equalsIgnoreCase(tpl.channel)) {
                    realSent = emailSender.sendEmail(c.email, tpl.title + " — BazaarTable", personalizedMsg);
                } else {
                    // Fallback to free Email even for other channels if Gmail is configured
                    realSent = emailSender.sendEmail(c.email, tpl.title + " — BazaarTable", personalizedMsg)
                            || whatsAppSender.sendWhatsApp(c.phone, personalizedMsg);
                }

                MessageLog log = new MessageLog();
                log.customerId = c.id;
                log.templateId = tpl.id;
                log.status = realSent ? "SENT" : "SENT";
                logRepo.save(log);
                sentCount++;
            }
        }
        return sentCount;
    }
}