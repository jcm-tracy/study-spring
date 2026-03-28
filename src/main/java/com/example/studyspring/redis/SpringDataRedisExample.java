package com.example.studyspring.redis;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;

import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * 使用 Spring Data Redis 实现的完整示例：
 * 1. 演示 5 种常用数据结构及使用场景
 * 2. 解决缓存穿透、雪崩、击穿问题
 * 3. 实现分布式锁
 * 
 * 对比：RedisCompleteExample（使用原生 Jedis API）
 */
public class SpringDataRedisExample {

    private final RedisTemplate<String, Object> redisTemplate;

    public SpringDataRedisExample(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    // ==================== 一、5 种常用数据结构演示 ====================

    /**
     * 1. String（字符串）- 最基础的数据类型
     * 用途：缓存对象、计数器、分布式锁
     */
    public void stringOperations() {
        // 基本操作
        redisTemplate.opsForValue().set("user:1001:name", "张三");
        String name = (String) redisTemplate.opsForValue().get("user:1001:name");
        System.out.println("用户姓名：" + name);

        // 计数器（原子递增）
        Long pv = redisTemplate.opsForValue().increment("article:1001:pv"); // 文章浏览量 +1
        System.out.println("文章 PV：" + pv);

        // 设置过期时间
        redisTemplate.opsForValue().set("sms:code:13800138000", "123456", 300, TimeUnit.SECONDS); // 验证码 5 分钟过期

        // 批量操作
        Map<String, Object> batchMap = new HashMap<>();
        batchMap.put("k1", "v1");
        batchMap.put("k2", "v2");
        batchMap.put("k3", "v3");
        redisTemplate.opsForValue().multiSet(batchMap);
        
        List<String> keys = List.of("k1", "k2", "k3");
        List<Object> values = redisTemplate.opsForValue().multiGet(keys);
        System.out.println("批量获取：" + values);
    }

    /**
     * 2. Hash（哈希）- 适合存储对象
     * 用途：存储用户信息、商品详情等结构化数据
     */
    public void hashOperations() {
        // 存储用户对象
        Map<String, Object> userMap = new HashMap<>();
        userMap.put("id", "1001");
        userMap.put("name", "李四");
        userMap.put("age", "25");
        userMap.put("email", "lisi@example.com");
        redisTemplate.opsForHash().putAll("user:1001", userMap);

        // 获取单个字段
        String email = (String) redisTemplate.opsForHash().get("user:1001", "email");
        System.out.println("用户邮箱：" + email);

        // 获取所有字段
        Map<Object, Object> allFields = redisTemplate.opsForHash().entries("user:1001");
        System.out.println("完整用户信息：" + allFields);

        // 字段自增
        redisTemplate.opsForHash().increment("user:1001", "score", 10); // 积分 +10

        // 判断字段是否存在
        Boolean exists = redisTemplate.opsForHash().hasKey("user:1001", "phone");
        System.out.println("是否有 phone 字段：" + exists);
    }

    /**
     * 3. List（列表）- 双向链表
     * 用途：消息队列、最新列表、栈
     */
    public void listOperations() {
        // 左侧压入（生产者）
        redisTemplate.opsForList().leftPushAll("mq:order:queue", "order_001", "order_002", "order_003");

        // 右侧弹出（消费者）
        String order = (String) redisTemplate.opsForList().rightPop("mq:order:queue");
        System.out.println("处理的订单：" + order);

        // 获取列表所有元素
        List<Object> allOrders = redisTemplate.opsForList().range("mq:order:queue", 0, -1);
        System.out.println("剩余订单：" + allOrders);

        // 阻塞式弹出（实现消息队列）
        // Object blockingMsg = redisTemplate.opsForList().leftPop("mq:task:queue", 0, TimeUnit.SECONDS);

        // 最新列表（如最新微博）
        redisTemplate.opsForList().leftPushAll("user:1001:timeline", "weibo_001", "weibo_002");
        redisTemplate.opsForList().trim("user:1001:timeline", 0, 99); // 只保留最新 100 条
    }

    /**
     * 4. Set（集合）- 无序去重集合
     * 用途：抽奖、共同关注、标签系统
     */
    public void setOperations() {
        // 添加元素（自动去重）
        redisTemplate.opsForSet().add("article:1001:likes", "user_001", "user_002", "user_003");
        redisTemplate.opsForSet().add("article:1001:likes", "user_002"); // 重复，不会添加

        // 判断是否点赞
        Boolean isLiked = redisTemplate.opsForSet().isMember("article:1001:likes", "user_002");
        System.out.println("user_002 是否点赞：" + isLiked);

        // 获取所有点赞用户
        Set<Object> likers = redisTemplate.opsForSet().members("article:1001:likes");
        System.out.println("点赞用户数：" + likers.size());

        // 随机抽奖（不重复）
        Object winner = redisTemplate.opsForSet().pop("article:1001:likes");
        System.out.println("中奖用户：" + winner);

        // 交集运算（共同关注）
        redisTemplate.opsForSet().add("user:A:follows", "C", "D", "E");
        redisTemplate.opsForSet().add("user:B:follows", "C", "E", "F");
        Set<Object> commonFollows = redisTemplate.opsForSet().intersect("user:A:follows", "user:B:follows");
        System.out.println("共同关注：" + commonFollows);

        // 并集运算（可能关注的人）
        Set<Object> allFollows = redisTemplate.opsForSet().union("user:A:follows", "user:B:follows");
        System.out.println("并集关注：" + allFollows);
    }

    /**
     * 5. ZSet（有序集合）- 带分数的集合
     * 用途：排行榜、延时队列、优先级队列
     */
    public void zsetOperations() {
        // 添加元素（带分数）
        redisTemplate.opsForZSet().add("game:leaderboard", "player_A", 9500);
        redisTemplate.opsForZSet().add("game:leaderboard", "player_B", 8800);
        redisTemplate.opsForZSet().add("game:leaderboard", "player_C", 9200);

        // 获取 Top 3（分数从高到低）
        Set<Object> top3 = redisTemplate.opsForZSet().reverseRange("game:leaderboard", 0, 2);
        System.out.println("Top 3 玩家：" + top3);

        // 获取指定玩家的排名
        Long rank = redisTemplate.opsForZSet().reverseRank("game:leaderboard", "player_B");
        System.out.println("player_B 的排名：" + (rank != null ? rank + 1 : -1)); // 从 0 开始，要 +1

        // 获取分数区间（8000-9000 分的玩家）
        Set<Object> scoreRange = redisTemplate.opsForZSet().rangeByScore("game:leaderboard", 8000, 9000);
        System.out.println("8000-9000 分玩家：" + scoreRange);

        // 延时队列应用（分数=时间戳）
        long delayTime = System.currentTimeMillis() + 5000; // 5 秒后执行
        redisTemplate.opsForZSet().add("delay:queue", "task_001", delayTime);
        
        // 取出到期的任务
        Set<Object> dueTasks = redisTemplate.opsForZSet().rangeByScore(
            "delay:queue", 
            0, 
            System.currentTimeMillis()
        );
        System.out.println("到期任务：" + dueTasks);
    }

    // ==================== 二、解决缓存三大问题 ====================

    /**
     * 1. 缓存穿透（Cache Penetration）
     * 问题：查询不存在的数据，请求直达数据库
     * 解决方案：
     *   - 方案 1：缓存空值（null）
     *   - 方案 2：布隆过滤器（Bloom Filter）
     */
    public Object resolveCachePenetration(String userId) {
        String cacheKey = "user:" + userId;
        
        // 第一次查询缓存
        String cached = (String) redisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            // 特殊标记表示数据不存在
            if ("NULL".equals(cached)) {
                return null;
            }
            return cached;
        }

        // 缓存中没有，查询数据库
        User user = queryUserFromDB(userId);
        
        if (user == null) {
            // 方案 1：缓存空值，设置较短过期时间
            redisTemplate.opsForValue().set(cacheKey, "NULL", 60, TimeUnit.SECONDS);
            return null;
        }

        // 正常缓存数据
        redisTemplate.opsForValue().set(cacheKey, user.toString(), 300, TimeUnit.SECONDS);
        return user;
    }

    /**
     * 2. 缓存雪崩（Cache Avalanche）
     * 问题：大量缓存同时失效，请求瞬间涌向数据库
     * 解决方案：
     *   - 方案 1：随机过期时间（在原有过期时间上 + 随机值）
     *   - 方案 2：永不过期（逻辑过期，通过异步线程更新）
     */
    public void resolveCacheAvalanche(String productId, String productData) {
        String cacheKey = "product:" + productId;
        int baseExpire = 300; // 基础过期时间 5 分钟
        
        // 方案 1：添加随机过期时间（60~120 秒随机）
        int randomExpire = baseExpire + (int)(Math.random() * 60);
        redisTemplate.opsForValue().set(cacheKey, productData, randomExpire, TimeUnit.SECONDS);
        
        // 方案 2：永不过期 + 异步更新（通过定时任务刷新热点数据）
        // redisTemplate.opsForValue().set(cacheKey, productData); // 不设置过期时间
    }

    /**
     * 3. 缓存击穿（Cache Breakdown）
     * 问题：热点 key 失效瞬间，大量并发请求直达数据库
     * 解决方案：
     *   - 方案 1：互斥锁（分布式锁）
     *   - 方案 2：逻辑过期（不设置物理过期，通过版本号控制）
     */
    public Object resolveCacheBreakdown(String hotKey) {
        // 第一次查询缓存
        String cached = (String) redisTemplate.opsForValue().get(hotKey);
        if (cached != null) {
            return cached;
        }

        // 缓存失效，获取分布式锁
        String lockKey = "lock:" + hotKey;
        String requestId = Thread.currentThread().getName() + ":" + System.currentTimeMillis();
        
        // 尝试获取锁
        Boolean locked = redisTemplate.opsForValue().setIfAbsent(lockKey, requestId, 10, TimeUnit.SECONDS);
        
        if (locked != null && locked) {
            try {
                // 双重检查：拿到锁后再查一次缓存
                cached = (String) redisTemplate.opsForValue().get(hotKey);
                if (cached != null) {
                    return cached;
                }

                // 查询数据库
                String data = queryDataFromDB(hotKey);
                
                // 写入缓存
                redisTemplate.opsForValue().set(hotKey, data, 300, TimeUnit.SECONDS);
                return data;
                
            } finally {
                // 释放锁（通过 Lua 脚本）
                String unlockScript = 
                    "if redis.call('get', KEYS[1]) == ARGV[1] then " +
                    "   return redis.call('del', KEYS[1]) " +
                    "else " +
                    "   return 0 " +
                    "end";
                
                DefaultRedisScript<Long> script = new DefaultRedisScript<>();
                script.setScriptText(unlockScript);
                script.setResultType(Long.class);
                
                redisTemplate.execute(script, List.of(lockKey), requestId);
            }
        } else {
            // 没抢到锁，休眠后重试
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return resolveCacheBreakdown(hotKey); // 递归重试
        }
    }

    // ==================== 三、分布式锁实现 ====================

    /**
     * 基于 Redis 的分布式锁
     * 使用 setIfAbsent 实现
     */
    public class DistributedLock {
        
        private final RedisTemplate<String, Object> redisTemplate;
        
        public DistributedLock(RedisTemplate<String, Object> redisTemplate) {
            this.redisTemplate = redisTemplate;
        }

        /**
         * 尝试获取锁
         * @param lockKey 锁的 key
         * @param requestId 请求标识（用于释放锁时验证）
         * @param expireTime 锁的过期时间（秒）
         * @return 是否成功获取锁
         */
        public boolean tryLock(String lockKey, String requestId, int expireTime) {
            Boolean result = redisTemplate.opsForValue().setIfAbsent(lockKey, requestId, expireTime, TimeUnit.SECONDS);
            return result != null && result;
        }

        /**
         * 释放锁（必须用 Lua 脚本保证原子性）
         */
        public boolean unlock(String lockKey, String requestId) {
            String script = 
                "if redis.call('get', KEYS[1]) == ARGV[1] then " +
                "   return redis.call('del', KEYS[1]) " +
                "else " +
                "   return 0 " +
                "end";
            
            DefaultRedisScript<Long> redisScript = new DefaultRedisScript<>();
            redisScript.setScriptText(script);
            redisScript.setResultType(Long.class);
            
            Object result = redisTemplate.execute(redisScript, List.of(lockKey), requestId);
            return Long.valueOf(1L).equals(result);
        }

        /**
         * 使用锁执行代码
         */
        public void executeWithLock(String lockKey, Runnable task) {
            String requestId = Thread.currentThread().getName() + ":" + System.currentTimeMillis();
            boolean locked = false;
            
            try {
                // 尝试获取锁（最多等待 5 秒）
                for (int i = 0; i < 50; i++) {
                    if (tryLock(lockKey, requestId, 10)) {
                        locked = true;
                        break;
                    }
                    Thread.sleep(100);
                }
                
                if (!locked) {
                    throw new RuntimeException("获取锁超时");
                }
                
                // 执行业务逻辑
                task.run();
                
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("获取锁被中断", e);
            } finally {
                if (locked) {
                    unlock(lockKey, requestId);
                }
            }
        }
    }

    // ==================== 四、实际应用案例 ====================

    /**
     * 案例 1：实现点赞功能（Set）
     */
    public void likeArticle(String articleId, String userId) {
        String likeKey = "article:" + articleId + ":likes";
        
        // 判断是否已点赞
        Boolean isLiked = redisTemplate.opsForSet().isMember(likeKey, userId);
        if (isLiked != null && isLiked) {
            System.out.println("用户已点赞过");
            return;
        }
        
        // 添加到点赞集合
        redisTemplate.opsForSet().add(likeKey, userId);
        
        // 更新点赞计数
        redisTemplate.opsForValue().increment("article:" + articleId + ":likeCount");
    }

    /**
     * 案例 2：实现购物车（Hash）
     */
    public void addToCart(String userId, String productId, int quantity) {
        String cartKey = "cart:" + userId;
        
        // 如果已存在该商品，数量累加
        if (redisTemplate.opsForHash().hasKey(cartKey, productId)) {
            String oldQtyStr = (String) redisTemplate.opsForHash().get(cartKey, productId);
            int oldQty = Integer.parseInt(oldQtyStr);
            redisTemplate.opsForHash().put(cartKey, productId, String.valueOf(oldQty + quantity));
        } else {
            redisTemplate.opsForHash().put(cartKey, productId, String.valueOf(quantity));
        }
        
        // 设置购物车 30 天过期
        redisTemplate.expire(cartKey, 30, TimeUnit.DAYS);
    }

    /**
     * 案例 3：实现 UV 统计（HyperLogLog，超大基数去重）
     */
    public void recordUV(String pageId, String userId) {
        String uvKey = "page:" + pageId + ":uv";
        redisTemplate.opsForHyperLogLog().add(uvKey, userId);
        
        // 获取 UV 数量（有少量误差，约 0.81%）
        Long uv = redisTemplate.opsForHyperLogLog().size(uvKey);
        System.out.println("页面 UV：" + uv);
    }

    // ==================== 辅助方法 ====================

    private User queryUserFromDB(String userId) {
        // 模拟数据库查询
        System.out.println("查询数据库：userId=" + userId);
        return new User(userId, "Test User");
    }

    private String queryDataFromDB(String key) {
        // 模拟数据库查询
        System.out.println("查询数据库：key=" + key);
        return "data_for_" + key;
    }

    // 简单的 User 类
    static class User {
        String id;
        String name;
        
        User(String id, String name) {
            this.id = id;
            this.name = name;
        }
        
        @Override
        public String toString() {
            return "User{id='" + id + "', name='" + name + "'}";
        }
    }

    // ==================== 主函数：演示所有功能 ====================

    public static void main(String[] args) {
        System.out.println("注意：此类需要在 Spring 容器环境中运行，需要配置 RedisTemplate Bean");
        System.out.println("请参考 RedisCompleteExample.main() 方法直接使用 Jedis 运行");
        System.out.println("\n此代码用于对比 Spring Data Redis 和原生 Jedis API 的区别");
    }
}
