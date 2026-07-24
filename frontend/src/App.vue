<template>
  <div id="app">
    <el-container style="height: 100vh;">
      <el-header style="background: #409EFF; color: #fff; line-height: 60px; font-size: 18px; padding-left: 20px;">
        Excel Formula Platform
      </el-header>
      <el-container>
        <el-aside width="220px" style="background: #f5f5f5;">
          <el-menu :default-active="$route.path" router style="height: 100%;">
            <el-menu-item index="/">Excel导入</el-menu-item>
            <el-menu-item index="/tables">数据源管理</el-menu-item>
            <el-menu-item index="/derived-fields">衍生字段</el-menu-item>
            <el-menu-item index="/stat-tables">统计表</el-menu-item>
          </el-menu>
        </el-aside>
        <el-main>
          <router-view />
        </el-main>
      </el-container>
    </el-container>
  </div>
</template>

<script>
export default { name: 'App' }
</script>

<style>
body { margin: 0; }
</style>
