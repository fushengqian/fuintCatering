<template>
  <div class="app-container">
    <el-form :model="queryParams" class="main-search" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <template v-if="showAdvanced">
      <el-form-item label="会员ID" prop="id">
        <el-input
          v-model="queryParams.id"
          placeholder="请输入会员ID"
          clearable
          style="width: 240px;"
          @keyup.enter="handleQuery(false)"
        />
      </el-form-item>
      <el-form-item label="会员号" prop="userNo">
        <el-input
          v-model="queryParams.userNo"
          placeholder="请输入会员号"
          clearable
          style="width: 240px;"
          @keyup.enter="handleQuery(false)"
        />
      </el-form-item>
      </template>
      <el-form-item label="手机号" prop="mobile">
        <el-input
          v-model="queryParams.mobile"
          placeholder="请输入会员手机号"
          clearable
          style="width: 240px;"
          @keyup.enter="handleQuery(false)"
        />
      </el-form-item>
      <el-form-item label="名称" prop="name">
        <el-input
          v-model="queryParams.name"
          placeholder="请输入会员名称"
          clearable
          style="width: 240px;"
          @keyup.enter="handleQuery(false)"
        />
      </el-form-item>
      <template v-if="showAdvanced">
      <el-form-item label="会员等级" prop="gradeId">
        <el-select
          v-model="queryParams.gradeId"
          clearable
          placeholder="会员等级"
        >
          <el-option v-for="grade in userGradeList" :key="grade.id" :label="grade.name" :value="grade.id"/>
        </el-select>
      </el-form-item>
      <el-form-item label="会员分组" prop="groupIds">
          <treeSelect :options="groupList" :multiple="true" @getValue="handleQueryGroup"></treeSelect>
      </el-form-item>
      <el-form-item label="会员标签" prop="tagIds">
        <el-select
          v-model="tagIds"
          multiple
          filterable
          clearable
          placeholder="会员标签"
        >
          <el-option
            v-for="item in userTagList"
            :key="item.id"
            :label="item.name"
            :value="item.id"
          ></el-option>
        </el-select>
      </el-form-item>
      </template>
      <el-form-item label="状态" prop="status">
        <el-select
          v-model="queryParams.status"
          placeholder="状态"
          clearable
          style="width: 100px"
        >
          <el-option key="A" label="启用" value="A"/>
          <el-option key="N" label="禁用" value="N"/>
        </el-select>
      </el-form-item>
      <template v-if="showAdvanced">
      <el-form-item label="注册时间">
        <el-date-picker
          v-model="queryParams.startTime"
          value-format="YYYY-MM-DD HH:mm:ss"
          type="datetime"
          style="width:200px"
          placeholder="开始时间"
        ></el-date-picker>
        <span class="sp"> ~ </span>
        <el-date-picker
          v-model="queryParams.endTime"
          value-format="YYYY-MM-DD HH:mm:ss"
          type="datetime"
          style="width:200px"
          placeholder="结束时间"
        ></el-date-picker>
      </el-form-item>
      <el-form-item label="所属店铺" prop="storeIds">
        <el-select v-model="storeIds" multiple filterable clearable placeholder="请选择店铺" style="width: 100%;">
          <el-option
            v-for="item in storeList"
            :key="item.id"
            :label="item.name"
            :value="item.id"
          ></el-option>
        </el-select>
      </el-form-item>
      </template>
      <el-form-item class="action">
        <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery(false)">搜索</el-button>
        <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button>
        <el-link type="primary" :underline="false" style="margin-left:8px;margin-right:8px" @click="showAdvanced = !showAdvanced">
          {{ showAdvanced ? '收起' : '展开' }}
          <i :class="showAdvanced ? 'el-icon-arrow-up' : 'el-icon-arrow-down'"></i>
        </el-link>
        <el-button
          type="primary"
          plain
          icon="el-icon-plus"
          size="mini"
          @click="handleAdd"
          v-hasPermi="['member:add']"
        >新增</el-button>
      </el-form-item>
      <el-form-item>
        <el-button
          icon="el-icon-download"
          size="mini"
          @click="handleQuery(true)"
        >导出</el-button>
      </el-form-item>
      <el-form-item>
        <el-upload
          v-hasPermi="['member:add']"
          class="upload-template"
          accept=".xls,.xlsx"
          :action="uploadAction"
          :limit="1"
          :auto-upload="true"
          :headers="uploadHeader"
          :show-file-list="false"
          :file-list="uploadMember"
          v-loading="uploading"
          :before-upload="beforeUpload"
          :on-success="handleUploadSuccess"
        >
          <el-button
            type="danger"
            icon="el-icon-upload"
            size="mini"
          >导入</el-button>
        </el-upload>
        <span class="download-template">
          <el-button type="text" icon="el-icon-download" @click="download('/backendApi/member/downloadTemplate')">
            下载模板
          </el-button>
        </span>
      </el-form-item>
    </el-form>

    <el-table ref="tables" v-loading="loading" :data="list" @selection-change="handleSelectionChange" :default-sort="defaultSort" @sort-change="handleSortChange">
      <el-table-column label="会员ID" prop="id" min-width="70"/>
      <el-table-column label="头像" align="center" width="80">
        <template #default="scope">
            <img v-if="scope.row.avatar" class="list-avatar" :src="scope.row.avatar">
            <img v-else class="list-avatar" src="@/assets/images/avatar.png">
        </template>
      </el-table-column>
      <el-table-column label="会员号" prop="userNo" width="150"/>
      <el-table-column label="名称" align="center" prop="name" />
      <el-table-column label="手机号" align="center" prop="mobile" width="100">
        <template #default="scope">
          <span>{{ scope.row.mobile ? scope.row.mobile : '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="会员等级" align="center" prop="gradeId" width="80">
        <template #default="scope">
          <span>{{ scope.row.gradeId ? getName(userGradeList, scope.row.gradeId) : '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="所属店铺" align="center" prop="storeId" width="120">
        <template #default="scope">
          <span>{{ scope.row.storeId ? scope.row.storeName: '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="余额" align="center" prop="balance">
        <template #default="scope">
          <div><span style="color:red;white-space:nowrap">{{ scope.row.balance ? scope.row.balance.toFixed(2) : '0.00' }}</span></div>
          <el-button
            class="mini-btn"
            type="primary"
            size="mini"
            @click="handleBalance(scope.row.id)"
            v-hasPermi="['balance:modify']"
          >充值</el-button>
        </template>
      </el-table-column>
      <el-table-column label="积分" align="center" prop="point">
        <template #default="scope">
          <div><span style="white-space:nowrap">{{ scope.row.point ? scope.row.point : '0.00' }}</span></div>
          <el-button
            class="mini-btn"
            type="primary"
            size="mini"
            @click="handlePoint(scope.row.id)"
            v-hasPermi="['point:modify']"
          >变更</el-button>
        </template>
      </el-table-column>
      <el-table-column label="注册时间" align="center" width="160" prop="createTime">
        <template #default="scope">
          <span>{{ parseTime(scope.row.createTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="活跃时间" align="center" width="160" prop="updateTime">
        <template #default="scope">
          <span>{{ parseTime(scope.row.updateTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" align="center" prop="status">
        <template #default="scope">
          <el-switch
            v-model="scope.row.status"
            active-value="A"
            inactive-value="N"
            @change="handleStatusChange(scope.row)"
          ></el-switch>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" width="220" fixed='right'>
        <template #default="scope">
          <el-button
            size="mini"
            type="text"
            icon="el-icon-view"
            v-hasPermi="['member:index']"
            @click="handleDetail(scope.row)"
            >详情</el-button
          >
          <el-button
            size="mini"
            type="text"
            icon="el-icon-edit"
            v-hasPermi="['member:add']"
            @click="handleUpdate(scope.row)"
          >修改</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-delete"
            v-hasPermi="['member:add']"
            @click="handleDelete(scope.row)"
          >删除</el-button>
          <el-dropdown size="mini" @command="(command) => handleCommand(command, scope.row)" v-hasPermi="['system:account:resetPwd', 'system:account:edit']">
                <span class="el-dropdown-link">
                  <i class="el-icon-d-arrow-right el-icon--right"></i>更多
                </span>
            <template #dropdown><el-dropdown-menu >
              <el-dropdown-item command="handleResetPwd" icon="el-icon-key" v-hasPermi="['system:account:edit']">重置密码</el-dropdown-item>
            </el-dropdown-menu></template>
          </el-dropdown>
        </template>
      </el-table-column>
    </el-table>

    <pagination
      v-show="total>0"
      :total="total"
      v-model:page="queryParams.page"
      v-model:limit="queryParams.pageSize"
      @pagination="getList"
    />

    <!-- 添加或修改对话框 -->
    <el-dialog :title="title" v-model="open" class="common-dialog" width="800px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="120px">
        <el-row>
          <el-col :span="24">
            <el-form-item label="会员名称" prop="name" style="width: 420px">
              <el-input v-model="form.name" placeholder="请输入会员名称" maxlength="30" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item label="所属店铺" prop="storeId">
              <el-select
                v-model="form.storeId"
                style="width: 300px"
                placeholder="所属店铺，空则为公共所有"
              >
                <el-option :key="0" label="公共所有" v-if="!this.$store.getters.storeId" :value="0"/>
                <el-option v-for="storeInfo in storeList" :key="storeInfo.id" :label="storeInfo.name" :value="storeInfo.id"/>
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item label="会员分组" prop="groupId">
               <treeSelect :options="groupList" :multiple="false" :value="form.groupInfo" @getValue="handleGroup"></treeSelect>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item label="会员标签" prop="tagIds">
              <el-select
                v-model="formTagIds"
                multiple
                filterable
                clearable
                placeholder="会员标签"
                style="width: 300px"
              >
                <el-option
                  v-for="item in userTagList"
                  :key="item.id"
                  :label="item.name"
                  :value="item.id"
                ></el-option>
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item label="会员等级" prop="gradeId">
                <el-select
                  v-model="form.gradeId"
                  placeholder="会员等级"
                  style="width: 300px"
                >
                  <el-option v-for="grade in userGradeList" :key="grade.id" :label="grade.name" :value="grade.id"/>
                </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item label="有效期限">
              <el-date-picker
                v-model="form.startTime"
                value-format="YYYY-MM-DD HH:mm:ss"
                type="datetime"
                placeholder="开始时间"
              ></el-date-picker>
              <span class="sp"> 至 </span>
              <el-date-picker
                v-model="form.endTime"
                value-format="YYYY-MM-DD HH:mm:ss"
                type="datetime"
                placeholder="结束时间"
              ></el-date-picker>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item label="会员号" prop="userNo">
              <el-input v-model="form.userNo" placeholder="请输入会员号，为空系统将自动分配" maxlength="30" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item label="手机号" prop="mobile">
              <el-input v-model="form.mobile" placeholder="请输入手机号" maxlength="30"/>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item label="性别" prop="sex">
              <el-radio-group v-model="form.sex">
                <el-radio :key="1" :label="1" :value="1">男</el-radio>
                <el-radio :key="0" :label="0" :value="0">女</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item label="身份证号" prop="idcard">
              <el-input v-model="form.idcard" placeholder="请输入身份证号" maxlength="30"/>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item label="生日" prop="birthday">
              <el-input v-model="form.birthday" placeholder="请输入生日，格式如：1990-01-01" maxlength="30"/>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item label="通讯地址" prop="address">
              <el-input v-model="form.address" placeholder="请输入通讯地址" maxlength="100"/>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item label="会员状态">
              <el-radio-group v-model="form.status">
                <el-radio key="A" label="A" value="A">正常</el-radio>
                <el-radio key="N" label="N" value="N">禁用</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>

        <el-row v-if="form.id">
          <el-col :span="24">
            <el-form-item label="注册来源">
              <el-radio-group v-model="form.source">
                <el-radio label="" v-if="!form.source">未知</el-radio>
                <el-radio label="wechat_login" v-if="form.source == 'wechat_login'">微信小程序</el-radio>
                <el-radio label="wechat_mp" v-if="form.source == 'wechat_mp'">微信公众号</el-radio>
                <el-radio label="backend_add" v-if="form.source == 'backend_add'">后台添加</el-radio>
                <el-radio label="register_by_account" v-if="form.source == 'register_by_account'">H5注册</el-radio>
                <el-radio label="mobile_login" v-if="form.source == 'mobile_login'">手机号登录注册</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>

        <el-row>
          <el-col :span="24">
            <el-form-item label="备注信息">
              <el-input v-model="form.description" type="textarea" placeholder="请输入内容"></el-input>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer><div  class="dialog-footer">
        <el-button type="primary" @click="submitForm">确定</el-button>
        <el-button @click="cancel">取消</el-button>
      </div></template>
    </el-dialog>

    <!-- 会员详情对话框 -->
    <el-dialog
      title="会员详情"
      v-model="detailOpen"
      class="common-dialog"
      width="1000px"
      append-to-body
    >
      <el-tabs v-model="detailTab" type="border-card" @tab-change="handleDetailTabChange">
        <!-- 基础信息 -->
        <el-tab-pane label="基础信息" name="base">
          <el-descriptions :column="2" border v-loading="detailLoading" class="member-detail-desc">
            <el-descriptions-item label="会员ID">{{ memberDetail.id }}</el-descriptions-item>
            <el-descriptions-item label="会员号">{{ memberDetail.userNo }}</el-descriptions-item>
            <el-descriptions-item label="名称">{{ memberDetail.name }}</el-descriptions-item>
            <el-descriptions-item label="手机号">{{ memberDetail.mobile }}</el-descriptions-item>
            <el-descriptions-item label="会员等级">{{ memberDetail.gradeId ? getName(detailGradeList, memberDetail.gradeId) : '-' }}</el-descriptions-item>
            <el-descriptions-item label="会员分组">
              {{ memberDetail.groupInfo ? memberDetail.groupInfo.name : '-' }}
            </el-descriptions-item>
            <el-descriptions-item label="性别">
              {{ memberDetail.sex == 1 ? '男' : (memberDetail.sex == 2 ? '女' : '未知') }}
            </el-descriptions-item>
            <el-descriptions-item label="生日">{{ memberDetail.birthday }}</el-descriptions-item>
            <el-descriptions-item label="身份证">{{ memberDetail.idcard }}</el-descriptions-item>
            <el-descriptions-item label="车号">{{ memberDetail.carNo }}</el-descriptions-item>
            <el-descriptions-item label="地址">{{ memberDetail.address }}</el-descriptions-item>
            <el-descriptions-item label="注册时间">{{ parseTime(memberDetail.createTime) }}</el-descriptions-item>
            <el-descriptions-item label="状态">
              {{ memberDetail.status == 'A' ? '正常' : '禁用' }}
            </el-descriptions-item>
            <el-descriptions-item label="备注" :span="2">{{ memberDetail.description }}</el-descriptions-item>
          </el-descriptions>
        </el-tab-pane>

        <!-- 余额流水 -->
        <el-tab-pane label="余额流水" name="balance">
          <el-table :data="balanceList" v-loading="detailListLoading.balance" size="small" border>
            <el-table-column label="单号" prop="orderSn" min-width="130" />
            <el-table-column label="变动金额" prop="amount" align="center" width="100" />
            <el-table-column label="说明" prop="description" min-width="160" />
            <el-table-column label="操作人" prop="operator" align="center" width="100" />
            <el-table-column label="时间" align="center" width="160">
              <template #default="scope">{{ parseTime(scope.row.createTime) }}</template>
            </el-table-column>
          </el-table>
          <pagination
            v-show="detailTotal.balance > 0"
            :total="detailTotal.balance"
            v-model:page="detailQuery.balance.page"
            v-model:limit="detailQuery.balance.pageSize"
            @pagination="loadBalanceList"
          />
        </el-tab-pane>

        <!-- 积分明细 -->
        <el-tab-pane label="积分明细" name="point">
          <el-table :data="pointList" v-loading="detailListLoading.point" size="small" border>
            <el-table-column label="单号" prop="orderSn" min-width="130" />
            <el-table-column label="变动积分" prop="amount" align="center" width="100" />
            <el-table-column label="说明" prop="description" min-width="160" />
            <el-table-column label="操作人" prop="operator" align="center" width="100" />
            <el-table-column label="时间" align="center" width="160">
              <template #default="scope">{{ parseTime(scope.row.createTime) }}</template>
            </el-table-column>
          </el-table>
          <pagination
            v-show="detailTotal.point > 0"
            :total="detailTotal.point"
            v-model:page="detailQuery.point.page"
            v-model:limit="detailQuery.point.pageSize"
            @pagination="loadPointList"
          />
        </el-tab-pane>

        <!-- 订单列表 -->
        <el-tab-pane label="订单列表" name="order">
          <el-table :data="orderList" v-loading="detailListLoading.order" size="small" border>
            <el-table-column label="订单号" prop="orderSn" min-width="160" />
            <el-table-column label="订单金额" prop="amount" align="center" width="100" />
            <el-table-column label="实付金额" prop="payAmount" align="center" width="100" />
            <el-table-column label="状态" prop="statusText" align="center" width="90" />
            <el-table-column label="下单时间" align="center" width="160" prop="createTime" />
          </el-table>
          <pagination
            v-show="detailTotal.order > 0"
            :total="detailTotal.order"
            v-model:page="detailQuery.order.page"
            v-model:limit="detailQuery.order.pageSize"
            @pagination="loadOrderList"
          />
        </el-tab-pane>

        <!-- 卡券列表 -->
        <el-tab-pane label="卡券列表" name="coupon">
          <el-table :data="couponList" v-loading="detailListLoading.coupon" size="small" border>
            <el-table-column label="券名称" prop="name" min-width="160" />
            <el-table-column label="类型" align="center" width="90">
              <template #default="scope">{{ couponTypeName(scope.row.type) }}</template>
            </el-table-column>
            <el-table-column label="面额 / 余额" align="center" width="110">
              <template #default="scope">
                {{ scope.row.type === 'P' ? scope.row.balance : scope.row.amount }}
              </template>
            </el-table-column>
            <el-table-column label="券码" prop="code" min-width="140" />
            <el-table-column label="状态" align="center" width="90">
              <template #default="scope">{{ couponStatusName(scope.row.status) }}</template>
            </el-table-column>
            <el-table-column label="有效期" prop="effectiveDate" align="center" width="140" />
          </el-table>
          <pagination
            v-show="detailTotal.coupon > 0"
            :total="detailTotal.coupon"
            v-model:page="detailQuery.coupon.page"
            v-model:limit="detailQuery.coupon.pageSize"
            @pagination="loadCouponList"
          />
        </el-tab-pane>

        <!-- 统计数据 -->
        <el-tab-pane label="统计数据" name="statistics">
          <div class="member-statistics" v-loading="statisticsLoading">
            <div class="member-stat-item">
              <div class="label">余额</div>
              <div class="value">¥{{ formatMoney(statistics.balance) }}</div>
            </div>
            <div class="member-stat-item">
              <div class="label">积分</div>
              <div class="value">{{ statistics.point || 0 }}</div>
            </div>
            <div class="member-stat-item">
              <div class="label">订单笔数</div>
              <div class="value">{{ statistics.orderCount || 0 }}</div>
            </div>
            <div class="member-stat-item">
              <div class="label">累计消费金额</div>
              <div class="value">¥{{ formatMoney(statistics.consumeAmount) }}</div>
            </div>
            <div class="member-stat-item">
              <div class="label">登录次数</div>
              <div class="value">{{ statistics.loginCount || 0 }}</div>
            </div>
            <div class="member-stat-item">
              <div class="label">优惠券数量</div>
              <div class="value">{{ statistics.couponCount || 0 }}</div>
            </div>
            <div class="member-stat-item">
              <div class="label">储值卡总金额</div>
              <div class="value">¥{{ formatMoney(statistics.prestoreAmount) }}</div>
            </div>
            <div class="member-stat-item">
              <div class="label">次卡数量</div>
              <div class="value">{{ statistics.timerCount || 0 }}</div>
            </div>
          </div>
        </el-tab-pane>
      </el-tabs>
      <template #footer><div class="dialog-footer">
        <el-button @click="detailOpen = false">关闭</el-button>
      </div></template>
    </el-dialog>

    <!-- 会员导入结果对话框 -->
    <el-dialog
      title="会员导入结果"
      v-model="importResultVisible"
      class="common-dialog"
      width="700px"
      append-to-body
    >
      <div class="import-result-summary">
        <span>共 <b>{{ importResult.total || 0 }}</b> 个会员</span>
        <span>成功 <b class="success">{{ importResult.success || 0 }}</b> 个</span>
        <span>失败 <b class="fail">{{ importResult.fail || 0 }}</b> 个</span>
      </div>
      <el-table
        v-if="importResult.failures && importResult.failures.length > 0"
        :data="importResult.failures"
        size="small"
        border
        max-height="360"
      >
        <el-table-column label="行号" prop="row" align="center" width="70" />
        <el-table-column label="会员名称" prop="name" min-width="120" />
        <el-table-column label="会员号" prop="userNo" min-width="130" />
        <el-table-column label="手机号" prop="mobile" min-width="120" />
        <el-table-column label="失败原因" prop="reason" min-width="180" />
      </el-table>
      <div v-else class="import-result-empty">全部导入成功</div>
      <template #footer><div class="dialog-footer">
        <el-button type="primary" @click="importResultVisible = false">知道了</el-button>
      </div></template>
    </el-dialog>
    <!-- 余额充值对话框 -->
    <balanceRecharge :showDialog="openBalance" :userId="userId" @closeDialog="closeDialog" @close="closeDialog"/>

    <!-- 积分充值对话框 -->
    <pointRecharge :showDialog="openPoint" :userId="userId" @closeDialog="closeDialog" @close="closeDialog"/>
  </div>
</template>

<script>
import { getMemberList, updateMemberStatus, getMemberInfo, getMemberStatistics, saveMember, deleteMember, resetMemberPwd } from "@/api/member";

import { getBalanceList } from "@/api/balance";
import { getPointList } from "@/api/point";
import { getOrderList } from "@/api/order";
import { getUserCouponList } from "@/api/coupon/userCoupon";
import { getUserTagList } from '@/api/member/userTag'
import balanceRecharge from "./balanceRecharge";
import pointRecharge from "./pointRecharge";
import { getToken } from '@/utils/auth';
export default {
  name: "MemberIndex",
  components: { balanceRecharge, pointRecharge },
  data() {
    return {
      // 遮罩层
      loading: true,
      // 标题
      title: "",
      // 选中数组
      ids: [],
      // 非多个禁用
      multiple: true,
      // 显示搜索条件
      showSearch: true,
      showAdvanced: false,
      // 总条数
      total: 0,
      // 表格数据
      list: [],
      // 会员等级列表
      userGradeList: [],
      // 会员分组列表
      groupList: [],
      // 会员标签列表
      userTagList: [],
      tagIds: [],
      formTagIds: [],
      // 店铺列表
      storeList: [],
      storeIds: [],
      // 是否显示修改对话框
      open: false,
      // 当前操作用户
      userId: '',
      // 是否弹层充值
      openBalance: false,
      // 是否弹层积分
      openPoint: false,
      // 会员导入结果
      importResultVisible: false,
      importResult: {},
      // 是否显示会员详情对话框
      detailOpen: false,
      detailTab: 'base',
      detailUserId: null,
      detailLoading: false,
      statisticsLoading: false,
      memberDetail: {},
      detailGradeList: [],
      statistics: {},
      detailLoaded: {},
      balanceList: [],
      pointList: [],
      orderList: [],
      couponList: [],
      detailListLoading: { balance: false, point: false, order: false, coupon: false },
      detailTotal: { balance: 0, point: 0, order: 0, coupon: 0 },
      detailQuery: {
        balance: { page: 1, pageSize: 10 },
        point: { page: 1, pageSize: 10 },
        order: { page: 1, pageSize: 10 },
        coupon: { page: 1, pageSize: 10 },
      },
      // 日期范围
      dateRange: [],
      // 默认排序
      defaultSort: {prop: 'updateTime', order: 'descending'},
      // 上传地址
      uploadAction: process.env.VUE_APP_SERVER_URL + 'backendApi/member/uploadMemberFile',
      // 隐藏上传
      hideUpload: false,
      uploadHeader: { 'Access-Token': getToken() },
      uploading: false,
      uploadMember: [],
      // 表单参数
      form: { id: '', name: '', storeId: '', groupId: '', groupInfo: {}, gradeId: '', mobile: '', userNo: '', startTime: '', endTime: '', sex: 1, idcard: '', birthday: '', address: '', status: "A", description: '' },
      // 查询参数
      queryParams: {
        page: 1,
        pageSize: 10,
        mobile: '',
        id: '',
        userNo: '',
        name: '',
        gradeId: '',
        groupIds: '',
        status: '',
        storeIds: '',
        tagIds: ''
      },
      // 表单校验
      rules: {
        name: [
          { required: true, message: "会员名称不能为空", trigger: "blur" },
          { min: 2, max: 200, message: '会员名称长度必须介于2 和 100 之间', trigger: 'blur' }
        ],
        gradeId: [{ required: true, message: "请选择会员等级", trigger: "blur" }]
      }
    };
  },
  created() {
    this.getList();
    this.getUserTagList()
  },
  methods: {
    // 获取会员标签列表
    getUserTagList() {
      getUserTagList().then((response) => {
        this.userTagList = response.data.list || []
      })
    },
    // 查询列表
    getList() {
      this.loading = true;
      this.queryParams.storeIds = this.storeIds ? this.storeIds.join(",") : '';
      this.queryParams.tagIds = this.tagIds ? this.tagIds.join(',') : '';
      getMemberList(this.addDateRange(this.queryParams, this.dateRange)).then( response => {
          this.list = response.data.paginationResponse.content;
          this.total = response.data.paginationResponse.totalElements;
          this.userGradeList = response.data.userGradeList;
          this.storeList = response.data.storeList;
          this.groupList = response.data.groupList;
          this.loading = false;
        }
      );
    },
    // 选中会员分组
    handleGroup(groupInfo) {
      if (groupInfo) {
          this.form.groupId = groupInfo.id;
      } else {
          this.form.groupId = '';
      }
    },
    handleQueryGroup(selected) {
      let groupIds = [];
      if (selected) {
          selected.forEach(function(item) {
             groupIds.push(item.id);
          })
      }
      this.queryParams.groupIds = groupIds.toString();
    },
    // 搜索按钮操作
    handleQuery(isExport) {
      this.queryParams.page = 1
      if (isExport == true) {
        this.exportExcel()
      } else {
        this.getList()
      }
    },
    // 导出excel
    exportExcel() {
      this.queryParams.storeIds = this.storeIds ? this.storeIds.join(',') : ''
      this.queryParams.tagIds = this.tagIds ? this.tagIds.join(',') : ''
      this.download('/backendApi/member/export', {
        ...this.queryParams,
      })
    },
    // 重置按钮操作
    resetQuery() {
      this.dateRange = [];
      this.resetForm("queryForm");
      this.queryParams.storeIds = '';
      this.storeIds = [];
      this.queryParams.tagIds = '';
      this.tagIds = [];
      this.showAdvanced = false;
      this.$refs.tables.sort(this.defaultSort.prop, this.defaultSort.order);
      this.handleQuery();
    },
    // 状态修改
    handleStatusChange(row) {
      let text = row.status == "A" ? "启用" : "禁用";
      this.$modal.confirm('确认要' + text + '"' + row.name + '"吗？').then(function() {
        return updateMemberStatus(row.id, row.status);
      }).then(() => {
        this.$modal.msgSuccess(text + "成功");
      }).catch(function() {
        row.status = row.status === "N" ? "A" : "N";
      });
    },
    // 多选框选中数据
    handleSelectionChange(selection) {
      this.ids = selection.map(item => item.id)
      this.multiple = !selection.length
    },
    // 排序触发事件
    handleSortChange(column, prop, order) {
      this.queryParams.orderByColumn = column.prop;
      this.queryParams.isAsc = column.order;
      this.getList();
    },
    // 余额充值操作
    handleBalance(userId) {
       this.openBalance = true;
       this.userId = userId.toString();
    },
    // 积分变更操作
    handlePoint(userId) {
       this.openPoint = true
       this.userId = userId.toString();
    },
    // 关闭对话框
    closeDialog(dialog) {
      console.log('closeDialog');
      if (dialog == 'balance') {
          this.openBalance = false;
      }
      if (dialog == 'point') {
          this.openPoint = false;
      }
      this.userId = "";
      this.getList();
    },
    // 新增按钮操作
    handleAdd() {
      this.reset();
      this.open = true;
      this.title = "新增会员";
    },
    // 表单重置
    reset() {
      this.resetForm("form");
      this.form.id = '';
      this.form.description = '';
      this.form.name = '';
      this.form.startTime = '';
      this.form.endTime = '';
      this.form.groupId = '';
      this.form.storeId = '';
      this.form.gradeId = '';
      this.form.userNo = '';
      this.form.mobile = '';
      this.form.groupInfo = {};
      this.formTagIds = [];
    },
    // 取消按钮
    cancel() {
      this.open = false;
      this.reset();
    },
    // 提交按钮
    submitForm: function() {
      this.$refs["form"].validate(valid => {
        if (valid) {
            // 将标签ID数组转为逗号分隔字符串
            const submitData = { ...this.form }
            submitData.tagIds = this.formTagIds ? this.formTagIds.join(',') : ''
            if (this.form.id) {
                saveMember(submitData).then(response => {
                  this.$modal.msgSuccess("修改会员成功");
                  this.open = false;
                  this.getList();
                });
            } else {
                saveMember(submitData).then(response => {
                  this.$modal.msgSuccess("新增会员成功");
                  this.open = false;
                  this.getList();
                });
            }
        }
      });
    },
    // 详情按钮操作
    handleDetail(row) {
      this.detailUserId = row.id
      this.detailTab = 'base'
      this.memberDetail = {}
      this.statistics = {}
      this.detailLoaded = {}
      this.detailQuery = {
        balance: { page: 1, pageSize: 10 },
        point: { page: 1, pageSize: 10 },
        order: { page: 1, pageSize: 10 },
        coupon: { page: 1, pageSize: 10 },
      }
      this.detailOpen = true
      this.loadMemberDetail()
      this.loadMemberStatistics()
    },
    loadMemberDetail() {
      if (!this.detailUserId) return
      this.detailLoading = true
      getMemberInfo(this.detailUserId)
        .then((response) => {
          this.memberDetail = response.data.memberInfo || {}
          this.detailGradeList = response.data.userGradeList || []
          this.detailLoading = false
        })
        .catch(() => {
          this.detailLoading = false
        })
    },
    loadMemberStatistics() {
      if (!this.detailUserId) return
      this.statisticsLoading = true
      getMemberStatistics(this.detailUserId)
        .then((response) => {
          this.statistics = response.data || {}
          this.statisticsLoading = false
        })
        .catch(() => {
          this.statisticsLoading = false
        })
    },
    // Tab 切换时懒加载明细列表
    handleDetailTabChange(tabName) {
      const name = typeof tabName === 'string' ? tabName : (tabName && tabName.props ? tabName.props.name : tabName && tabName.name)
      if (this.detailLoaded[name]) return
      if (name === 'balance') this.loadBalanceList()
      else if (name === 'point') this.loadPointList()
      else if (name === 'order') this.loadOrderList()
      else if (name === 'coupon') this.loadCouponList()
    },
    loadBalanceList() {
      this.detailListLoading.balance = true
      getBalanceList({ userId: this.detailUserId, ...this.detailQuery.balance })
        .then((response) => {
          const p = response.data.paginationResponse || {}
          this.balanceList = p.content || []
          this.detailTotal.balance = p.totalElements || 0
          this.detailLoaded.balance = true
          this.detailListLoading.balance = false
        })
        .catch(() => {
          this.detailListLoading.balance = false
        })
    },
    loadPointList() {
      this.detailListLoading.point = true
      getPointList({ userId: this.detailUserId, ...this.detailQuery.point })
        .then((response) => {
          const p = response.data.paginationResponse || {}
          this.pointList = p.content || []
          this.detailTotal.point = p.totalElements || 0
          this.detailLoaded.point = true
          this.detailListLoading.point = false
        })
        .catch(() => {
          this.detailListLoading.point = false
        })
    },
    loadOrderList() {
      this.detailListLoading.order = true
      getOrderList({ userId: this.detailUserId, ...this.detailQuery.order })
        .then((response) => {
          const p = response.data.paginationResponse || {}
          this.orderList = p.content || []
          this.detailTotal.order = p.totalElements || 0
          this.detailLoaded.order = true
          this.detailListLoading.order = false
        })
        .catch(() => {
          this.detailListLoading.order = false
        })
    },
    loadCouponList() {
      this.detailListLoading.coupon = true
      getUserCouponList({ userId: this.detailUserId, ...this.detailQuery.coupon })
        .then((response) => {
          const p = response.data.paginationResponse || {}
          this.couponList = p.content || []
          this.detailTotal.coupon = p.totalElements || 0
          this.detailLoaded.coupon = true
          this.detailListLoading.coupon = false
        })
        .catch(() => {
          this.detailListLoading.coupon = false
        })
    },
    couponTypeName(type) {
      if (type === 'C') return '优惠券'
      if (type === 'P') return '储值卡'
      if (type === 'T') return '次卡'
      return '-'
    },
    couponStatusName(status) {
      const names = { A: '未使用', B: '已使用', C: '已过期', D: '已删除', E: '待领取' }
      return names[status] || '-'
    },
    formatMoney(value) {
      return Number(value || 0).toFixed(2)
    },
    // 修改按钮操作
    handleUpdate(row) {
      this.reset();
      const id = row.id || this.ids;
      getMemberInfo(id).then(response => {
          this.form = response.data.memberInfo;
          // 设置会员标签
          if (response.data.memberInfo.tags && response.data.memberInfo.tags.length > 0) {
              this.formTagIds = response.data.memberInfo.tags.map(tag => tag.id)
          } else {
              this.formTagIds = []
          }
          this.open = true;
          this.title = "编辑会员";
      });
    },
    // 删除按钮操作
    handleDelete(row) {
      const name = row.name;
      this.$modal.confirm('确定删除"' + name + '"的会员信息？').then(function() {
        return deleteMember(row.id);
      }).then(() => {
        this.getList();
        this.$modal.msgSuccess("删除成功");
      }).catch(() => {});
    },
    // 更多操作触发
    handleCommand(command, row) {
      switch (command) {
        case "handleResetPwd":
          this.handleResetPwd(row);
          break;
        default:
          break;
      }
    },
    // 重置密码按钮操作
    handleResetPwd(row) {
      this.$prompt('重置会员号："' + row.userNo + '"的密码', "提示", {
        confirmButtonText: "确定",
        cancelButtonText: "取消",
        closeOnClickModal: false,
        inputPattern: /^.{6,30}$/,
        inputErrorMessage: "会员密码长度必须介于5和20之间"
      }).then(({ value }) => {
        resetMemberPwd({ userId: row.id, password: value }).then(response => {
          this.$modal.msgSuccess("修改成功，新密码是：" + value);
        });
      }).catch(() => {});
    },
    beforeUpload() {
      this.uploading = true;
    },
    handleUploadSuccess(data) {
      if (data && data.code == '200') {
        this.getList();
        const result = data.data || {};
        const fail = result.fail || 0;
        if (fail > 0) {
          this.importResult = result;
          this.importResultVisible = true;
        } else {
          this.$modal.msgSuccess('会员导入成功，共导入 ' + (result.total || 0) + ' 个会员');
        }
      } else {
        this.$modal.msgError((data && data.message) ? data.message : '会员导入失败');
      }
      this.uploadGoods = [];
      this.uploading = false;
    }
  }
};
</script>
<style scoped lang="scss">
:deep(.upload-template .el-upload) {
  height: auto;
  width: auto;
  line-height: 30px;
  border-radius: 4px;
}
.action {
  margin-left: 30px
}
.member-detail-desc {
  min-height: 180px;
}
.member-statistics {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 12px;
  min-height: 120px;
  padding: 4px;
}
.member-stat-item {
  padding: 16px 12px;
  border: 1px solid #ebeef5;
  border-radius: 6px;
  text-align: center;
  background: #fafafa;
}
.member-stat-item .label {
  font-size: 12px;
  color: #909399;
  margin-bottom: 8px;
}
.member-stat-item .value {
  font-size: 18px;
  font-weight: 600;
  color: #303133;
}
:deep(.mini-btn.el-button) {
  height: 22px;
  padding: 0 8px;
  font-size: 12px;
  line-height: 20px;
  background-color: #eaf7f5;
  border-color: #a9dcd6;
  color: #3a9e97;
  &:hover, &:focus {
    background-color: #d9f0ec;
    border-color: #8ecfc8;
    color: #2b857f;
  }
}
.import-result-summary {
  margin-bottom: 12px;
  font-size: 14px;
  span {
    margin-right: 24px;
  }
  b.success {
    color: #67c23a;
  }
  b.fail {
    color: #f56c6c;
  }
}
.import-result-empty {
  text-align: center;
  color: #909399;
  padding: 20px 0;
}
</style>
