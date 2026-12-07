package th.ac.ipm.auth.users;

import java.util.List;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;
import th.ac.ipm.auth.platform.master.UserAccount;

/** Adds visible account directory examples to a new database; existing account data is never overwritten. */
@Component
@Order(30)
public class UserAccountSeeder implements ApplicationRunner {
    private final MongoTemplate mongo;
    public UserAccountSeeder(MongoTemplate mongo) { this.mongo = mongo; }
    @Override public void run(ApplicationArguments args) {
        if (mongo.count(new Query(), UserAccount.class, "user_accounts") != 0) return;
        mongo.insertAll(List.of(account("U-0001","สมชาย ใจดี","admin@t14.test","081-234-5678","เชียงใหม่","Admin","active"),
                account("U-0002","วิภา ตรวจดี","verifier@t14.test","089-345-6789","กรุงเทพมหานคร","Verifier","active"),
                account("U-0003","ประยูร ทำนาดี","farmer@t14.test","086-456-7890","สุพรรณบุรี","Farmer","active"),
                account("U-0004","มาลี เกษตรไทย","malee@example.org","092-567-8901","ขอนแก่น","Farmer","suspended"),
                account("U-0005","กมลชนก แสงทอง","public@t14.test","095-678-9012","เชียงราย","Public","active")));
    }
    private static UserAccount account(String id,String name,String email,String phone,String address,String role,String status) {
        UserAccount u=new UserAccount();u.id=id;u.name=name;u.email=email;u.phone=phone;u.address=address;u.role=role;u.status=status;return u;
    }
}
