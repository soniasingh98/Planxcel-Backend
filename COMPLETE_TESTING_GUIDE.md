# PlanXcel - Complete Fixed Setup Guide

## ✅ What Was Fixed

The issue was a **path mapping mismatch**:
- Your `application.properties` has `server.servlet.context-path=/api`
- This means ALL endpoints automatically get `/api` prefix
- Your controllers should use `/auth`, `/sprints`, `/tasks` (WITHOUT `/api`)
- The `/api` is added automatically by the context path

## 🚀 Now Test This Way

### **Step 1: Register as LEAD**
```
POST http://localhost:8080/api/auth/register
Content-Type: application/json

{
  "username": "leaduser",
  "email": "lead@example.com",
  "password": "Password123",
  "role": "LEAD"
}
```

✅ **Expected Response (201 Created):**
```json
{
  "userId": 1,
  "username": "leaduser",
  "email": "lead@example.com",
  "role": "LEAD",
  "token": "eyJhbGciOiJIUzUxMiJ9...",
  "message": "User registered successfully"
}
```

---

### **Step 2: Register as EMPLOYEE**
```
POST http://localhost:8080/api/auth/register
Content-Type: application/json

{
  "username": "employeeuser",
  "email": "employee@example.com",
  "password": "Password123",
  "role": "EMPLOYEE"
}
```

**Save both tokens!**

---

### **Step 3: Login as LEAD**
```
POST http://localhost:8080/api/auth/login
Content-Type: application/json

{
  "username": "leaduser",
  "password": "Password123"
}
```

**Save the token from response**

---

### **Step 4: Test Sprint Creation (LEAD only)**

Add this header to your request:
```
Authorization: Bearer {token_from_login}
```

```
POST http://localhost:8080/api/sprints
Authorization: Bearer {your_token}
Content-Type: application/json

{
  "name": "Sprint 1",
  "description": "First sprint",
  "startDate": "2025-12-06",
  "endDate": "2025-12-20"
}
```

✅ **Expected:** 201 Created with sprint details

---

### **Step 5: Test Sprint Get (All Users)**
```
GET http://localhost:8080/api/sprints
Authorization: Bearer {your_token}
```

✅ **Expected:** 200 OK with list of sprints

---

### **Step 6: Create Task (LEAD only)**
```
POST http://localhost:8080/api/tasks
Authorization: Bearer {lead_token}
Content-Type: application/json

{
  "sprintId": 1,
  "title": "Implement login",
  "description": "Create JWT login",
  "acceptanceCriteria": "User can login",
  "assigneeId": 2
}
```

✅ **Expected:** 201 Created

---

### **Step 7: Get Tasks in Sprint (All Users)**
```
GET http://localhost:8080/api/tasks/sprint/1
Authorization: Bearer {your_token}
```

✅ **Expected:** 200 OK with tasks

---

### **Step 8: Get My Tasks (Employees)**
```
GET http://localhost:8080/api/tasks/assigned/me
Authorization: Bearer {employee_token}
```

✅ **Expected:** 200 OK with assigned tasks

---

### **Step 9: Update Task**
```
PUT http://localhost:8080/api/tasks/1
Authorization: Bearer {your_token}
Content-Type: application/json

{
  "status": "IN_DEV",
  "title": "Updated title"
}
```

✅ **Expected:** 200 OK

---

### **Step 10: Delete Task (LEAD only)**
```
DELETE http://localhost:8080/api/tasks/1
Authorization: Bearer {lead_token}
```

✅ **Expected:** 204 No Content

---

## 📋 Role-Based Access Control

| Endpoint | LEAD | EMPLOYEE | Public |
|----------|------|----------|--------|
| POST /auth/register | ✅ | ✅ | ✅ |
| POST /auth/login | ✅ | ✅ | ✅ |
| POST /sprints | ✅ | ❌ | ❌ |
| GET /sprints | ✅ | ✅ | ❌ |
| PUT /sprints/{id} | ✅ | ❌ | ❌ |
| DELETE /sprints/{id} | ✅ | ❌ | ❌ |
| POST /tasks | ✅ | ❌ | ❌ |
| GET /tasks | ✅ | ✅ | ❌ |
| PUT /tasks/{id} | ✅ | ✅* | ❌ |
| DELETE /tasks/{id} | ✅ | ❌ | ❌ |

*EMPLOYEE can only update tasks assigned to them

---

## 📦 What Changed

### Files Modified:
1. **AuthController.java** - Changed `@RequestMapping("/api/auth")` to `@RequestMapping("/auth")`
2. **SprintController.java** - Changed `@RequestMapping("/api/sprints")` to `@RequestMapping("/sprints")`
3. **TaskController.java** - Changed `@RequestMapping("/api/tasks")` to `@RequestMapping("/tasks")`
4. **SecurityConfig.java** - Updated paths to remove `/api` prefix (context-path adds it)
5. **JwtAuthenticationFilter.java** - Updated filter paths (still using `/api` since context-path adds it)

**Why?** Because `server.servlet.context-path=/api` in `application.properties` automatically adds `/api` to all endpoints.

---

## ✅ Testing Checklist

- [ ] Register as LEAD - Should work
- [ ] Register as EMPLOYEE - Should work
- [ ] Login - Should return token
- [ ] Create Sprint as LEAD - Should work
- [ ] Create Sprint as EMPLOYEE - Should fail (403)
- [ ] Get Sprints - Should work for both
- [ ] Create Task as LEAD - Should work
- [ ] Create Task as EMPLOYEE - Should fail (403)
- [ ] Get Tasks - Should work for both
- [ ] Get My Tasks as EMPLOYEE - Should show assigned tasks
- [ ] Update Task as LEAD - Should work
- [ ] Update Task as EMPLOYEE - Should work only if assigned
- [ ] Delete Task as LEAD - Should work
- [ ] Delete Task as EMPLOYEE - Should fail (403)

---

## 🔑 Key Points

1. **Token Format:** Always use `Authorization: Bearer {token}`
2. **Role Values:** Use `"LEAD"` or `"EMPLOYEE"` (not `"ROLE_LEAD"`)
3. **Context Path:** URLs start with `/api` because `server.servlet.context-path=/api`
4. **Enum Conversion:** String `"LEAD"` is automatically converted to Role.LEAD enum
5. **Database:** Tables are auto-created on first run with `spring.jpa.hibernate.ddl-auto=update`

---

Now rebuild and test! It should work perfectly! 🎉

