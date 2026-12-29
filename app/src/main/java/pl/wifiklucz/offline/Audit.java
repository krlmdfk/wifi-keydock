package pl.wifiklucz.offline;

import java.util.*;

/** One row per network. Results contain IDs and classifications, never passwords. */
final class Audit {
    enum Filter { ALL, REVIEW, WEAK, REUSED, DUE, MEDIUM, STRONG, LINKED }
    static final class Entry {
        final String id;
        final PasswordStrength.Level level;
        final long age;
        final boolean linked,reused,due;
        Entry(Book.Net n,Book.Secret k,PasswordStrength.Level level,boolean linked,boolean reused,long now){
            id=n.id;this.level=level;this.linked=linked;this.reused=reused;
            age=Math.max(0,now-k.changed)/86400000L;
            due=n.days>0&&age>=n.days;
        }
        boolean review(){return level==PasswordStrength.Level.WEAK||reused||due;}
        boolean matches(Filter filter){
            switch(filter){
                case REVIEW:return review();
                case WEAK:return level==PasswordStrength.Level.WEAK;
                case MEDIUM:return level==PasswordStrength.Level.MEDIUM;
                case STRONG:return level==PasswordStrength.Level.STRONG;
                case DUE:return due;
                case REUSED:return reused;
                case LINKED:return linked;
                default:return true;
            }
        }
        int priority(){return matches(Filter.WEAK)?0:reused?1:due?2:matches(Filter.MEDIUM)?3:4;}
    }
    final List<Entry> rows=new ArrayList<>();
    final int favorites,groups;
    private final int[] counts=new int[Filter.values().length];
    int count(Filter f){return counts[f.ordinal()];}
    Audit(Book b,long now){
        Map<String,Integer> uses=new HashMap<>(),copies=new HashMap<>();
        Map<String,PasswordStrength.Level> levels=new HashMap<>();
        Set<String> names=new HashSet<>();
        int stars=0;
        for(Book.Net n:b.nets.values()){
            if(n.favorite)stars++;
            if(!n.group.isEmpty())names.add(n.group);
            uses.put(n.key,uses.getOrDefault(n.key,0)+1);
        }
        favorites=stars;groups=names.size();
        for(String id:uses.keySet()){
            String value=b.keys.get(id).value;
            copies.put(value,copies.getOrDefault(value,0)+1);
            levels.put(id,new PasswordStrength(value).level);
        }
        for(Book.Net n:b.nets.values()){
            Book.Secret k=b.secret(n);
            Entry row=new Entry(n,k,levels.get(n.key),uses.get(n.key)>1,copies.get(k.value)>1,now);
            rows.add(row);
            for(Filter f:Filter.values())if(row.matches(f))counts[f.ordinal()]++;
        }
        rows.sort(Comparator.comparingInt(Entry::priority)
            .thenComparing(e->b.nets.get(e.id).title(),String.CASE_INSENSITIVE_ORDER));
    }
}
