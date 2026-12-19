package com.opspilot.config;

import com.opspilot.entity.AgentSkill;
import com.opspilot.entity.Category;
import com.opspilot.entity.Role;
import com.opspilot.entity.User;
import com.opspilot.entity.enums.RoleName;
import com.opspilot.repository.AgentSkillRepository;
import com.opspilot.repository.CategoryRepository;
import com.opspilot.repository.RoleRepository;
import com.opspilot.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("dev")
public class DevDataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final CategoryRepository categoryRepository;
    private final AgentSkillRepository agentSkillRepository;
    private final PasswordEncoder passwordEncoder;

    public DevDataSeeder(
            UserRepository userRepository,
            RoleRepository roleRepository,
            CategoryRepository categoryRepository,
            AgentSkillRepository agentSkillRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.categoryRepository = categoryRepository;
        this.agentSkillRepository = agentSkillRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() == 0) {
            Role adminRole = roleRepository.findByName(RoleName.ADMIN).orElseThrow();
            Role agentRole = roleRepository.findByName(RoleName.AGENT).orElseThrow();
            Role employeeRole = roleRepository.findByName(RoleName.EMPLOYEE).orElseThrow();

            createUser("Aarav Kulkarni", "admin@opspilot.local", "Admin@1234", adminRole,
                    "IT Operations", "Platform Administrator", false, 10);
            createUser("Priya Nair", "agent.network@opspilot.local", "Agent@1234", agentRole,
                    "Infrastructure Support", "Senior Network Specialist", true, 12);
            createUser("Rohan Deshmukh", "agent.apps@opspilot.local", "Agent@1234", agentRole,
                    "Workplace IT", "Application Support Engineer", true, 10);
            createUser("Neha Sharma", "employee@opspilot.local", "Employee@1234", employeeRole,
                    "Product Engineering", "Software Engineer", false, 10);
        }

        if (agentSkillRepository.count() == 0) {
            User networkAgent = userRepository.findByEmailIgnoreCase("agent.network@opspilot.local").orElse(null);
            User appsAgent = userRepository.findByEmailIgnoreCase("agent.apps@opspilot.local").orElse(null);
            if (networkAgent != null) {
                assignSkill(networkAgent, "network-vpn", 5);
                assignSkill(networkAgent, "hardware-laptops", 4);
                assignSkill(networkAgent, "servers-applications", 4);
            }
            if (appsAgent != null) {
                assignSkill(appsAgent, "email-collaboration", 5);
                assignSkill(appsAgent, "software-installation", 5);
                assignSkill(appsAgent, "account-access", 4);
                assignSkill(appsAgent, "printers-peripherals", 3);
            }
        }
    }

    private void createUser(
            String fullName,
            String email,
            String rawPassword,
            Role role,
            String department,
            String jobTitle,
            boolean agentAvailable,
            int maxActiveTickets
    ) {
        User user = new User();
        user.setFullName(fullName);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setRole(role);
        user.setDepartment(department);
        user.setJobTitle(jobTitle);
        user.setActive(true);
        user.setAgentAvailable(agentAvailable);
        user.setMaxActiveTickets(maxActiveTickets);
        userRepository.save(user);
    }

    private void assignSkill(User agent, String categorySlug, int level) {
        Category category = categoryRepository.findBySlugIgnoreCase(categorySlug).orElse(null);
        if (category == null) {
            return;
        }
        AgentSkill skill = new AgentSkill();
        skill.setAgent(agent);
        skill.setCategory(category);
        skill.setProficiencyLevel(level);
        agentSkillRepository.save(skill);
    }
}
