// OnlineStudentManagementSystem.java
// A single-file demo integrating Spring + Hibernate
// Demonstrates DI, CRUD, and Transaction Management

package com.example.studentmgmt;

import org.springframework.context.annotation.*;
import org.springframework.transaction.annotation.*;
import org.springframework.orm.hibernate5.*;
import org.hibernate.*;
import org.hibernate.cfg.*;
import javax.persistence.*;
import javax.sql.DataSource;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import java.util.*;

// ===================== ENTITY =====================
@Entity
@Table(name = "students")
class Student {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    private String name;
    private String course;
    private double feeBalance;

    public Student() {}
    public Student(String name, String course, double feeBalance) {
        this.name = name;
        this.course = course;
        this.feeBalance = feeBalance;
    }

    // Getters/Setters
    public int getId() { return id; }
    public String getName() { return name; }
    public String getCourse() { return course; }
    public double getFeeBalance() { return feeBalance; }
    public void setName(String name) { this.name = name; }
    public void setCourse(String course) { this.course = course; }
    public void setFeeBalance(double feeBalance) { this.feeBalance = feeBalance; }

    @Override
    public String toString() {
        return "Student{id=" + id + ", name='" + name + "', course='" + course + "', feeBalance=" + feeBalance + '}';
    }
}

// ===================== DAO =====================
interface StudentDAO {
    void save(Student s);
    Student get(int id);
    List<Student> getAll();
    void update(Student s);
    void delete(int id);
}

@Repository
@Transactional
class StudentDAOImpl implements StudentDAO {

    private final SessionFactory sessionFactory;

    public StudentDAOImpl(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    private Session getSession() {
        return sessionFactory.getCurrentSession();
    }

    public void save(Student s) { getSession().save(s); }

    public Student get(int id) { return getSession().get(Student.class, id); }

    public List<Student> getAll() {
        return getSession().createQuery("from Student", Student.class).list();
    }

    public void update(Student s) { getSession().update(s); }

    public void delete(int id) {
        Student s = get(id);
        if (s != null) getSession().delete(s);
    }
}

// ===================== SERVICE =====================
interface StudentService {
    void addStudent(Student s);
    void payFee(int id, double amount);
    void refundFee(int id, double amount);
    void showAllStudents();
}

@Service
@Transactional
class StudentServiceImpl implements StudentService {

    private final StudentDAO dao;

    public StudentServiceImpl(StudentDAO dao) {
        this.dao = dao;
    }

    public void addStudent(Student s) {
        dao.save(s);
        System.out.println("✅ Student added: " + s);
    }

    public void payFee(int id, double amount) {
        Student s = dao.get(id);
        if (s != null) {
            s.setFeeBalance(s.getFeeBalance() - amount);
            dao.update(s);
            System.out.println("💰 Fee paid: " + amount + " for " + s.getName());
        }
    }

    public void refundFee(int id, double amount) {
        Student s = dao.get(id);
        if (s != null) {
            s.setFeeBalance(s.getFeeBalance() + amount);
            dao.update(s);
            System.out.println("↩️ Fee refunded: " + amount + " to " + s.getName());
        }
    }

    public void showAllStudents() {
        System.out.println("📋 Student List:");
        dao.getAll().forEach(System.out::println);
    }
}

// ===================== SPRING CONFIGURATION =====================
@Configuration
@EnableTransactionManagement
@ComponentScan(basePackages = "com.example.studentmgmt")
class AppConfig {

    @Bean
    public DataSource dataSource() {
        DriverManagerDataSource ds = new DriverManagerDataSource();
        ds.setDriverClassName("com.mysql.cj.jdbc.Driver");
        ds.setUrl("jdbc:mysql://localhost:3306/studentdb?useSSL=false");
        ds.setUsername("root");    // change if needed
        ds.setPassword("root");    // change if needed
        return ds;
    }

    @Bean
    public LocalSessionFactoryBean sessionFactory() {
        LocalSessionFactoryBean sf = new LocalSessionFactoryBean();
        sf.setDataSource(dataSource());
        sf.setAnnotatedClasses(Student.class);

        Properties props = new Properties();
        props.put("hibernate.dialect", "org.hibernate.dialect.MySQL8Dialect");
        props.put("hibernate.hbm2ddl.auto", "update");
        props.put("hibernate.show_sql", "true");
        sf.setHibernateProperties(props);
        return sf;
    }

    @Bean
    public HibernateTransactionManager transactionManager(SessionFactory sf) {
        return new HibernateTransactionManager(sf);
    }

    @Bean
    public StudentDAO studentDAO(SessionFactory sf) {
        return new StudentDAOImpl(sf);
    }

    @Bean
    public StudentService studentService(StudentDAO dao) {
        return new StudentServiceImpl(dao);
    }
}

// ===================== MAIN CLASS =====================
public class OnlineStudentManagementSystem {
    public static void main(String[] args) {
        AnnotationConfigApplicationContext context = 
                new AnnotationConfigApplicationContext(AppConfig.class);

        StudentService service = context.getBean(StudentService.class);

        // --- Demonstration ---
        Student s1 = new Student("Alice", "B.Tech", 20000);
        Student s2 = new Student("Bob", "MBA", 25000);

        service.addStudent(s1);
        service.addStudent(s2);

        service.showAllStudents();

        service.payFee(s1.getId(), 5000);
        service.refundFee(s2.getId(), 2000);

        service.showAllStudents();

        context.close();
    }
}
