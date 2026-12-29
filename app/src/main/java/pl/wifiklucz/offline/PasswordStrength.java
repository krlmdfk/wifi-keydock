package pl.wifiklucz.offline;

import java.util.Arrays;

/** Short local estimate for display only. Never used to accept or reject a password. */
final class PasswordStrength {
    enum Level { EMPTY, WEAK, MEDIUM, STRONG }
    final Level level;
    final boolean predictable;
    final int count;
    private static final String[] COMMON={
        "password","passw0rd","hasło","haslo","h4slo","qwerty","qwertz",
        "admin","letmein","welcome","zaq1","1qaz","iloveyou","changeme","keydock"
    };

    PasswordStrength(CharSequence input){
        count=Character.codePointCount(input,0,input.length());
        if(count==0){level=Level.EMPTY;predictable=false;return;}
        int[] chars=new int[count];
        int distinct=0, useful=0, run=1, longest=1, same=1, repeat=1;
        try{
            for(int i=0,pos=0;i<count;i++){
                int cp=Character.codePointAt(input,pos);
                pos+=Character.charCount(cp);
                if(Character.isWhitespace(cp)||Character.isSpaceChar(cp)||Character.isISOControl(cp)
                   ||Character.getType(cp)==Character.FORMAT)continue;
                int c=Character.toLowerCase(cp);
                int j=0;
                while(j<useful&&chars[j]!=c)j++;
                if(j==useful)distinct++;
                if(useful>0){
                    int diff=c-chars[useful-1];
                    same=diff==0?same+1:1;
                    repeat=Math.max(repeat,same);
                    run=Math.abs(diff)!=1?1:useful>1&&chars[useful-1]-chars[useful-2]==diff?run+1:2;
                    longest=Math.max(longest,run);
                }
                chars[useful++]=c;
            }
            predictable=distinct<6||repeat>=4||longest>=5||repeated(chars,useful)||common(chars,useful);
            level=useful<12||predictable?Level.WEAK:
                useful>=16&&distinct>=10?Level.STRONG:Level.MEDIUM;
        }finally{Arrays.fill(chars,0);}
    }
    private static boolean repeated(int[] chars,int n){
        // Catch a repeated word with a short suffix as well as exact repetitions.
        for(int period=1;period<=n/2;period++){
            int i=period;
            while(i<n&&chars[i]==chars[i-period])i++;
            if(i>=2*period&&i>=n-2)return true;
        }
        return false;
    }
    private static boolean common(int[] chars,int n){
        for(String word:COMMON){
            for(int i=0;i+word.length()<=n;i++){
                int j=0;
                while(j<word.length()&&chars[i+j]==word.charAt(j))j++;
                if(j==word.length())return true;
            }
        }
        return false;
    }
}
