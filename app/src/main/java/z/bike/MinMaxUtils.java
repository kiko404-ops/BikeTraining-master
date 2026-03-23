package z.bike;

public class MinMaxUtils {

    int max;
    int min;
    int sum;
    int count;
    void init(int v){
        if(v>max){
            max = v;
        }
        if(v<min||min==0){
            min = v;
        }
        if(v>0){
            count++;
            sum += v;
        }
    }
    public int getMax(){
        if(count==0){
            return 0;
        }
        return max;
    }
    public int getMin(){
        if(count==0){
            return 0;
        }
        return min;
    }
    public int getAvg(){
        if(count==0){
            return 0;
        }
        return sum/count;
    }
}
