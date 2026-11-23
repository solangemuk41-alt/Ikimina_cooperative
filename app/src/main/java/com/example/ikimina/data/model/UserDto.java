package com.example.ikimina.data.model;

import com.google.gson.annotations.SerializedName;

public class UserDto {
    @SerializedName("id")
    private long id;

    @SerializedName("role_id")
    private int roleId;

    @SerializedName("role_name")
    private String roleName;

    @SerializedName("role")
    private String role;

    @SerializedName("cooperative_id")
    private Long cooperativeId;

    @SerializedName("cooperative_name")
    private String cooperativeName;

    @SerializedName("member_number")
    private String memberNumber;

    @SerializedName("full_name")
    private String fullName;

    @SerializedName("email")
    private String email;

    @SerializedName("phone")
    private String phone;

    @SerializedName("status")
    private String status;

    @SerializedName("profile_photo")
    private String profilePhoto;

    @SerializedName("national_id")
    private String nationalId;

    @SerializedName("province")
    private String province;

    @SerializedName("district")
    private String district;

    @SerializedName("sector")
    private String sector;

    @SerializedName("cell")
    private String cell;

    @SerializedName("village")
    private String village;

    @SerializedName("must_change_password")
    private boolean mustChangePassword;

    public long getId() { return id; }
    public int getRoleId() { return roleId; }
    public String getRoleName() { return roleName != null ? roleName : role; }
    public String getRole() { return getRoleName(); }
    public Long getCooperativeId() { return cooperativeId; }
    public String getCooperativeName() { return cooperativeName; }
    public String getMemberNumber() { return memberNumber; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getStatus() { return status; }
    public String getProfilePhoto() { return profilePhoto; }
    public void setProfilePhoto(String profilePhoto) { this.profilePhoto = profilePhoto; }
    public String getNationalId() { return nationalId; }
    public void setNationalId(String nationalId) { this.nationalId = nationalId; }
    public String getProvince() { return province; }
    public String getDistrict() { return district; }
    public String getSector() { return sector; }
    public String getCell() { return cell; }
    public String getVillage() { return village; }
    public boolean isMustChangePassword() { return mustChangePassword; }
    public void setMustChangePassword(boolean mustChangePassword) { this.mustChangePassword = mustChangePassword; }
}
