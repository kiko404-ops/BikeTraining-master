package test;

import java.util.HashSet;

public class TTT {
    public static void main(String[] args) {
        HashSet<Character> chs= new HashSet<Character>();
        System.out.println("hello world");
        String string = "hello world";
        string.substring(0, 5);
        char [] chars = string.toCharArray();
        for (char c : chars) {
            if(chs.contains(c)){
            }
            chs.add(c);
        }

    }
    public boolean isOk(HashSet<Character> chs,String s){
        chs.clear();
        char [] chars = s.toCharArray();
        for (char c : chars) {
            if(chs.contains(c)){
                return false;
            }
            chs.add(c);
        }
        return true;
    }
    public int lengthOfLongestSubstring(String str) {
        HashSet<Character> chs = new HashSet<>();
        int len = str.length();
        if(isOk(chs,str))return len;
        for(int k = len;--k>1;){
           for(int e = len-k;e<=len;e++){
               if(isOk(chs,str.substring(e-k,e))){
                   return k;
               }
           }
        }
        return 1;
    }
}
