# Library Bigscreen Frontend MVP

当前前端是一个轻量静态大屏页面，直接对接后端接口：

- `GET /api/screen/home`
- `GET /api/admin/status`
- `GET /api/admin/db-check`

## 本地预览

任选一种方式：

1. 用任意静态服务打开 `frontend`
2. 或直接双击 `index.html` 进行基础静态预览

更推荐使用本地静态服务，这样浏览器跨域行为更稳定。

## 页面模块

- 顶部总览信息
- 运行总览卡片
- 借阅趋势图
- 热门图书排行
- 馆藏分类分布
- 系统状态面板

## 对接说明

默认接口地址写在：

- [app.js](/Users/charles/Documents/New%20project/frontend/assets/app.js)

当前为：

```js
const API_BASE = "http://127.0.0.1:8080";
```

如果后端地址变更，直接修改这个常量即可。
