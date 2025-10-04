package com.jingxu.taobaodemo.result;

import lombok.Data;
import lombok.NoArgsConstructor;
@Data
@NoArgsConstructor
public class Result {
    String msg;
    Object data;
    public static Result success(){
        return new Result();
    }
    public static Result success(Object data){
        return new Result(data);
    }
    public static Result success(String msg){
        return new Result(msg);
    }
    public static Result success(String msg,Object data){
        return new Result(data, msg);
    }
    public static Result error(){
        return new Result();
    }
    public static Result error(String msg){
        return new Result(msg);
    }

    public Result(Object data, String msg) {
        this.data = data;
        this.msg = msg;
    }

    public Result(String msg) {
        this.msg = msg;
    }

    public Result(Object data) {
        this.data = data;
    }
}
