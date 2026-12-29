package pl.wifiklucz.offline;

import static pl.wifiklucz.offline.PasswordStrength.Level.*;

public final class PasswordStrengthTest {
    static int checks;
    static void expect(String value,PasswordStrength.Level expected){
        PasswordStrength actual=new PasswordStrength(new StringBuilder(value));
        if(actual.level!=expected)throw new AssertionError("case "+checks+": "+actual.level);
        checks++;
    }
    public static void main(String[] args){
        expect("",EMPTY);
        expect("A",WEAK);
        expect("A123456!",WEAK);
        expect("Aaaaaaa!",WEAK);
        expect("Hasło1234567890!",WEAK);
        expect("pAsSwOrD!222rPTSWyj",WEAK);
        expect("ZyXwVu98765432!a",WEAK);
        expect("aBcdefgHiJKLmnop",WEAK);
        expect("MiXeD?42MiXeD?42!",WEAK);
        expect("Aaaaaaa!xR58+Miel",WEAK);
        expect("A           123!x ",WEAK);
        expect("Łódź8!mR3gQp",MEDIUM);
        expect("W9!yVm3n+K2d",MEDIUM);
        expect("W9!yVm3n+K2dzrA",MEDIUM);
        expect("W9!yVm3n+K2dzrAL",STRONG);
        expect("W9!yVm3n+K2dzrA😀",STRONG);
        expect("W9!yVm3n+K2dzr😀",MEDIUM);
        expect("Zimny Bursztyn!9 Lago",STRONG);
        if(!new Book.PasswordRules("A123456!").valid())throw new AssertionError("Rating cannot override policy");
        System.out.println("PASS "+checks+" rating cases, minimum requirements kept separate");
    }
}
