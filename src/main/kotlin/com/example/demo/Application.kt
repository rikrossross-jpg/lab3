package com.example.demo

import jakarta.persistence.*
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Controller
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.*

@SpringBootApplication
class Application

fun main(args: Array<String>) {
    runApplication<Application>(*args)
}

/* ================= ENTITIES ================= */

@Entity
@Table(name = "students")
class Student(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    val name: String,

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "student_hobbies",
        joinColumns = [JoinColumn(name = "student_id")],
        inverseJoinColumns = [JoinColumn(name = "hobby_id")]
    )
    val hobbies: Set<Hobby> = emptySet()
)

@Entity
@Table(name = "hobbies")
class Hobby(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @Column(unique = true)
    val name: String
)

/* ================= REPOSITORIES ================= */

interface StudentRepository : JpaRepository<Student, Long> {

    @Query(
        value = """
        SELECT DISTINCT s.*
        FROM students s
        JOIN student_hobbies sh ON s.id = sh.student_id
        JOIN hobbies h ON h.id = sh.hobby_id
        WHERE (:name IS NULL OR s.name ILIKE '%' || :name || '%')
          AND (:hobby IS NULL OR h.name ILIKE '%' || :hobby || '%')
        """,
        nativeQuery = true
    )
    fun filter(
        @Param("name") name: String?,
        @Param("hobby") hobby: String?
    ): List<Student>
}


interface HobbyRepository : JpaRepository<Hobby, Long> {
    fun findByName(name: String): Hobby?
}

/* ================= CONTROLLER ================= */

@Controller
@Transactional
class WebController(
    private val studentRepo: StudentRepository,
    private val hobbyRepo: HobbyRepository
) {

    @GetMapping("/")
    @ResponseBody
    fun page(
        @RequestParam(required = false) name: String?,
        @RequestParam(required = false) hobby: String?
    ): String {

        val students = studentRepo.filter(name, hobby)

        val list = students.joinToString("") {
            "<li><b>${it.name}</b> — ${it.hobbies.joinToString { h -> h.name }}</li>"
        }

        return """
            <html>
            <body>
                <h2>Add student</h2>
                <form method="post" action="/add">
                    Name: <input name="name"/><br/>
                    Hobbies (comma): <input name="hobbies"/><br/>
                    <button>Add</button>
                </form>

                <h2>Filter</h2>
                <form method="get">
                    Name: <input name="name"/>
                    Hobby: <input name="hobby"/>
                    <button>Filter</button>
                </form>

                <h2>Students</h2>
                <ul>
                    $list
                </ul>
            </body>
            </html>
        """.trimIndent()
    }

    @PostMapping("/add")
    fun add(
        @RequestParam name: String,
        @RequestParam hobbies: String
    ): String {

        val hobbyEntities = hobbies.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { hobbyRepo.findByName(it) ?: hobbyRepo.save(Hobby(name = it)) }
            .toSet()

        studentRepo.save(Student(name = name, hobbies = hobbyEntities))
        return "redirect:/"
    }
}
