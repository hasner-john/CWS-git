package rest.commune;
import java.util.LinkedHashMap;
import java.util.Map;
public final class Dto {
    private Dto(){}
    public static Map<String,Object> ok(Object data){Map<String,Object> r=new LinkedHashMap<String,Object>();r.put("success",true);r.put("message","");r.put("data",data);return r;}
    public static Map<String,Object> ok(String msg,Object data){Map<String,Object> r=new LinkedHashMap<String,Object>();r.put("success",true);r.put("message",msg);r.put("data",data);return r;}
    public static Map<String,Object> error(String message){Map<String,Object> r=new LinkedHashMap<String,Object>();r.put("success",false);r.put("message",message);r.put("data",null);return r;}
}
